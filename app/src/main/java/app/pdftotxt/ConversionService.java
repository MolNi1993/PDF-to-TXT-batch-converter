package app.pdftotxt;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.database.Cursor;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;

import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Foreground service that converts the PDFs, so the work continues when the app is in the
 * background. Android 15+ allows this kind of service ("data sync") 6 hours per day; when the
 * limit is reached, {@link #onTimeout(int, int)} stops the job cleanly.
 */
public class ConversionService extends Service implements ConversionState.Listener {
    static final String TEMP_PREFIX = "pdf-input-";
    static final String ACTION_START = "app.pdftotxt.action.START";
    static final String ACTION_CANCEL = "app.pdftotxt.action.CANCEL";

    private static final String TAG = "Service";
    private static final String CHANNEL = "conversion";
    private static final int NOTIFICATION_ID = 1;
    private static final int DONE_NOTIFICATION_ID = 2;
    private static final long WAKE_LOCK_TIMEOUT_MS = 6L * 60 * 60 * 1000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ConversionState state = ConversionState.INSTANCE;
    private PowerManager.WakeLock wakeLock;
    private Thread worker;
    private long lastNotification;
    private long lastReport;
    private volatile boolean timedOut;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_CANCEL.equals(action)) {
            DebugLog.i(TAG, "Cancel requested");
            requestCancel();
            if (worker == null) stopSelf(startId);
            return START_NOT_STICKY;
        }
        ConversionState.Job job = state.job;
        if (!ACTION_START.equals(action) || job == null || worker != null) {
            DebugLog.w(TAG, "Start ignored (action " + action + ", job " + (job != null) + ", busy " + (worker != null) + ")");
            if (worker == null) {
                if (ACTION_START.equals(action)) {
                    // Android requires startForeground() after startForegroundService(), even when there is nothing to do.
                    createChannel();
                    goForeground();
                    stopForeground(STOP_FOREGROUND_REMOVE);
                }
                stopSelf(startId);
            }
            return START_NOT_STICKY;
        }
        createChannel();
        goForeground();
        acquireWakeLock();
        state.addListener(this);
        timedOut = false;
        worker = new Thread(() -> run(job), "conversion");
        worker.start();
        DebugLog.i(TAG, "Conversion thread started");
        return START_NOT_STICKY;
    }

    /** Called by Android 15+ when the daily 6-hour limit for this service type is used up. */
    @Override
    public void onTimeout(int startId, int fgsType) {
        DebugLog.w(TAG, "Android background time limit reached (onTimeout, type " + fgsType + ")");
        timedOut = true;
        requestCancel();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        if (worker != null) {
            DebugLog.i(TAG, "Service destroyed while running – cancelling");
            state.cancelRequested.set(true);
        }
        state.removeListener(this);
        releaseWakeLock();
        super.onDestroy();
    }

    private void requestCancel() {
        state.cancelRequested.set(true);
        if (state.running && !state.cancelling) {
            state.cancelling = true;
            state.changed();
        }
        updateNotification(true);
    }

    // ----- conversion ------------------------------------------------------------------------

    private static final class Source {
        final Uri uri;
        final String name;
        final long size;

        Source(Uri uri, String name, long size) {
            this.uri = uri;
            this.name = name;
            this.size = size;
        }
    }

    /** Error with a message meant for the result list. */
    private static final class UserError extends Exception {
        UserError(String message) {
            super(message);
        }
    }

    private boolean cancelled() {
        return state.cancelRequested.get();
    }

    private void run(ConversionState.Job job) {
        long started = SystemClock.elapsedRealtime();
        int ok = 0;
        int failed = 0;
        String summary;
        boolean complete = false;
        try {
            DebugLog.i(TAG, "Job: " + (job.useFolder ? "folder " + describe(job.inputFolder) : job.files.size() + " selected file(s)")
                    + " → " + describe(job.outputFolder));
            List<Source> sources = job.useFolder ? findPdfs(job.inputFolder) : namedFiles(job.files);
            DebugLog.i(TAG, "PDF files found: " + sources.size());
            if (cancelled()) {
                summary = getString(R.string.cancelled);
            } else if (sources.isEmpty()) {
                summary = getString(R.string.no_pdfs);
            } else {
                List<String> existing = outputNames(job.outputFolder);
                DebugLog.i(TAG, "Files already in the output folder: " + existing.size());
                long[] sizes = new long[sources.size()];
                for (int i = 0; i < sizes.length; i++) sizes[i] = sources.get(i).size;
                double[] weights = Progress.weights(sizes);
                final int count = sources.size();
                main.post(() -> {
                    state.searching = false;
                    state.fileCount = count;
                    state.changed();
                });
                for (int i = 0; i < count; i++) {
                    if (cancelled()) break;
                    Source source = sources.get(i);
                    final int index = i;
                    main.post(() -> {
                        state.fileIndex = index;
                        state.fileName = source.name;
                        state.page = 0;
                        state.pageCount = 0;
                        state.fraction = Progress.overall(weights, index, 0);
                        state.changed();
                    });
                    long fileStart = SystemClock.elapsedRealtime();
                    DebugLog.i(TAG, "File " + (i + 1) + "/" + count + ": " + source.name + " (" + source.size + " bytes)");
                    try {
                        String text = extract(source, index, weights);
                        if (cancelled()) break;
                        if (text.trim().isEmpty()) throw new UserError(getString(R.string.err_no_text));
                        String outputName = Names.uniqueTxtName(source.name, existing);
                        writeText(job.outputFolder, outputName, text);
                        existing.add(outputName);
                        ok++;
                        addResult("✓ " + source.name + " → " + outputName);
                        DebugLog.i(TAG, "  written " + outputName + ": " + text.length() + " characters in "
                                + (SystemClock.elapsedRealtime() - fileStart) + " ms");
                    } catch (PdfText.CancelledException e) {
                        DebugLog.i(TAG, "  cancelled during " + source.name);
                        break;
                    } catch (OutOfMemoryError e) {
                        failed++;
                        addResult("✗ " + source.name + ": " + getString(R.string.err_memory));
                        DebugLog.e(TAG, "  out of memory", e);
                    } catch (Exception e) {
                        failed++;
                        addResult("✗ " + source.name + ": " + userMessage(e));
                        DebugLog.e(TAG, "  failed: " + source.name, e);
                    }
                    report(index, weights, 1, 0, 0, true);
                }
                if (cancelled()) {
                    summary = getString(R.string.cancelled_summary, ok, failed);
                } else {
                    complete = true;
                    summary = getString(R.string.done, ok, failed,
                            Progress.formatDuration(SystemClock.elapsedRealtime() - state.startTime));
                }
            }
        } catch (Exception e) {
            DebugLog.e(TAG, "Job failed", e);
            summary = getString(R.string.folder_error, userMessage(e));
        }
        if (timedOut) summary = getString(R.string.timeout) + "\n" + summary;
        DebugLog.i(TAG, "Job finished in " + (SystemClock.elapsedRealtime() - started) + " ms: ok " + ok + ", failed " + failed
                + (cancelled() ? ", cancelled" : ""));
        final String message = summary;
        final boolean done = complete;
        main.post(() -> finishJob(message, done));
    }

    private void finishJob(String message, boolean complete) {
        state.end(message, complete);
        state.removeListener(this);
        worker = null;
        stopForeground(STOP_FOREGROUND_REMOVE);
        if (!state.screenVisible) showDoneNotification(message);
        releaseWakeLock();
        stopSelf();
    }

    private void addResult(String line) {
        main.post(() -> {
            state.results.add(line);
            state.changed();
        });
    }

    private void report(int index, double[] weights, double fileFraction, int page, int pageCount, boolean force) {
        long now = SystemClock.elapsedRealtime();
        if (!force && now - lastReport < 100) return;
        lastReport = now;
        double overall = Progress.overall(weights, index, fileFraction);
        main.post(() -> {
            state.fraction = overall;
            if (pageCount > 0) {
                state.page = page;
                state.pageCount = pageCount;
            }
            state.changed();
        });
    }

    private String userMessage(Throwable e) {
        if (e instanceof UserError) return e.getMessage();
        if (e instanceof InvalidPasswordException) return getString(R.string.err_password);
        if (e instanceof FileNotFoundException || e instanceof SecurityException) {
            return getString(R.string.err_open) + (e.getLocalizedMessage() == null ? "" : " (" + e.getLocalizedMessage() + ")");
        }
        String message = e.getLocalizedMessage();
        return message == null || message.isEmpty() ? e.getClass().getSimpleName() : message;
    }

    private static String describe(Uri uri) {
        return uri == null ? "-" : String.valueOf(uri.getLastPathSegment());
    }

    private List<Source> namedFiles(List<Uri> files) {
        List<Source> sources = new ArrayList<>();
        for (Uri uri : files) {
            String name = null;
            long size = 0;
            try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    name = cursor.getString(0);
                    if (!cursor.isNull(1)) size = cursor.getLong(1);
                }
            } catch (Exception e) {
                DebugLog.e(TAG, "Name/size not readable for " + describe(uri), e);
            }
            if (name == null) name = uri.getLastPathSegment() == null ? Names.FALLBACK + ".pdf" : uri.getLastPathSegment();
            sources.add(new Source(uri, name, size));
        }
        return sources;
    }

    private List<Source> findPdfs(Uri treeUri) throws Exception {
        List<Source> sources = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        scanFolder(treeUri, DocumentsContract.getTreeDocumentId(treeUri), sources, visited, 0);
        return sources;
    }

    private void scanFolder(Uri treeUri, String folderId, List<Source> sources, Set<String> visited, int depth) throws Exception {
        if (cancelled() || depth > 64 || !visited.add(folderId)) return;
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderId);
        String[] columns = {
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
        };
        try (Cursor cursor = getContentResolver().query(children, columns, null, null, null)) {
            if (cursor == null) throw new UserError(getString(R.string.err_folder));
            while (cursor.moveToNext() && !cancelled()) {
                String id = cursor.getString(0);
                String name = cursor.getString(1);
                String mime = cursor.getString(2);
                long size = cursor.isNull(3) ? 0 : cursor.getLong(3);
                if (id == null || name == null) continue;
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    scanFolder(treeUri, id, sources, visited, depth + 1);
                } else if ("application/pdf".equalsIgnoreCase(mime) || name.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
                    sources.add(new Source(DocumentsContract.buildDocumentUriUsingTree(treeUri, id), name, size));
                }
            }
        }
    }

    private String extract(Source source, int index, double[] weights) throws Exception {
        File temp = File.createTempFile(TEMP_PREFIX, ".pdf", getCacheDir());
        try {
            long copied = 0;
            try (InputStream in = getContentResolver().openInputStream(source.uri);
                 OutputStream out = new FileOutputStream(temp)) {
                if (in == null) throw new UserError(getString(R.string.err_open));
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    if (cancelled()) throw new PdfText.CancelledException();
                    out.write(buffer, 0, count);
                    copied += count;
                    if (source.size > 0) {
                        report(index, weights, Progress.fileFraction((double) copied / source.size, 0, 0), 0, 0, false);
                    }
                }
            }
            if (cancelled()) throw new PdfText.CancelledException();
            report(index, weights, Progress.fileFraction(1, 0, 0), 0, 0, true);
            DebugLog.i(TAG, "  copied " + copied + " bytes");
            return PdfText.extract(temp, getCacheDir(), state.cancelRequested,
                    (done, pages) -> report(index, weights, Progress.fileFraction(1, done, pages), done, pages,
                            done == 0 || done == pages));
        } finally {
            if (!temp.delete()) temp.deleteOnExit();
        }
    }

    private List<String> outputNames(Uri treeUri) throws Exception {
        List<String> names = new ArrayList<>();
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri));
        try (Cursor cursor = getContentResolver().query(children, new String[]{DocumentsContract.Document.COLUMN_DISPLAY_NAME}, null, null, null)) {
            if (cursor == null) throw new UserError(getString(R.string.err_output));
            while (cursor.moveToNext()) names.add(cursor.getString(0));
        }
        return names;
    }

    private void writeText(Uri treeUri, String name, String text) throws Exception {
        Uri parent = DocumentsContract.buildDocumentUriUsingTree(treeUri, DocumentsContract.getTreeDocumentId(treeUri));
        Uri created = DocumentsContract.createDocument(getContentResolver(), parent, "text/plain", name);
        if (created == null) throw new UserError(getString(R.string.err_create));
        try (OutputStream out = getContentResolver().openOutputStream(created, "w")) {
            if (out == null) throw new UserError(getString(R.string.err_write));
            out.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            try {
                DocumentsContract.deleteDocument(getContentResolver(), created);
            } catch (Exception ignored) {
                // nothing more to do
            }
            throw e;
        }
    }

    // ----- notification, wake lock -----------------------------------------------------------

    @Override
    public void onConversionChanged() {
        updateNotification(false);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW);
        channel.setShowBadge(false);
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.createNotificationChannel(channel);
    }

    private Notification.Builder builder() {
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : legacyBuilder();
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        builder.setSmallIcon(R.drawable.ic_stat_convert)
                .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT))
                .setShowWhen(false);
        return builder;
    }

    @SuppressWarnings("deprecation")
    private Notification.Builder legacyBuilder() {
        return new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);
    }

    private Notification progressNotification() {
        int percent = Progress.percent(state.fraction);
        long elapsed = state.elapsedMs();
        long remaining = Progress.remainingMs(elapsed, state.fraction);
        String text;
        if (state.cancelling) text = getString(R.string.cancel_requested);
        else if (state.searching) text = getString(R.string.searching);
        else text = getString(R.string.processing, state.fileIndex + 1, state.fileCount, state.fileName);
        String times = getString(R.string.elapsed, Progress.formatDuration(elapsed)) + " · "
                + (remaining < 0 ? getString(R.string.remaining_unknown) : getString(R.string.remaining, Progress.formatDuration(remaining)));
        Notification.Builder builder = builder()
                .setContentTitle(getString(R.string.notif_running) + " · " + Ui.percent(this, percent))
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text + "\n" + times))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setProgress(1000, (int) Math.round(state.fraction * 1000), state.searching);
        if (!state.cancelling) {
            Intent cancel = new Intent(this, ConversionService.class).setAction(ACTION_CANCEL);
            PendingIntent pending = PendingIntent.getService(this, 1, cancel, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            builder.addAction(new Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_stat_cancel),
                    getString(R.string.cancel), pending).build());
        }
        if (Build.VERSION.SDK_INT >= 31) builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return builder.build();
    }

    private void goForeground() {
        Notification notification = progressNotification();
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
            } else {
                startForeground(NOTIFICATION_ID, notification);
            }
            DebugLog.i(TAG, "Foreground service started");
        } catch (RuntimeException e) {
            DebugLog.e(TAG, "Foreground start refused – conversion continues while the app is open", e);
        }
    }

    private void updateNotification(boolean force) {
        if (worker == null) return;
        long now = SystemClock.elapsedRealtime();
        if (!force && now - lastNotification < 1000) return;
        lastNotification = now;
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        try {
            if (manager != null) manager.notify(NOTIFICATION_ID, progressNotification());
        } catch (RuntimeException e) {
            DebugLog.e(TAG, "Notification update failed", e);
        }
    }

    private void showDoneNotification(String message) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager == null) return;
        try {
            Notification notification = builder()
                    .setContentTitle(getString(R.string.notif_done))
                    .setContentText(message)
                    .setStyle(new Notification.BigTextStyle().bigText(message))
                    .setAutoCancel(true)
                    .build();
            manager.notify(DONE_NOTIFICATION_ID, notification);
        } catch (RuntimeException e) {
            DebugLog.e(TAG, "Done notification failed", e);
        }
    }

    private void acquireWakeLock() {
        PowerManager power = (PowerManager) getSystemService(POWER_SERVICE);
        if (power == null) return;
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PDFtoTXT:conversion");
        wakeLock.setReferenceCounted(false);
        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
    }

    private void releaseWakeLock() {
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
        wakeLock = null;
    }
}
