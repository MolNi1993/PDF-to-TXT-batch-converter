package app.pdftotxt;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Detailed debug log as a .txt file. Every app start gets its own file in the app's private
 * storage (folder "debug_logs"); it is created only when something is logged while logging is
 * active (see {@link DebugPolicy}). Files leave the device only when the user shares or saves them.
 */
final class DebugLog {
    private DebugLog() { }

    private static final String DIR = "debug_logs";
    private static final String PREFIX = "PDF-TXT_debug_";
    private static final int MAX_FILES = 50;
    private static final long MAX_FILE_BYTES = 5L * 1024 * 1024;

    private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "debug-log");
        t.setDaemon(true);
        return t;
    });

    @SuppressLint("StaticFieldLeak") // application context only
    private static Context app;
    private static File dir;
    private static volatile File sessionFile;
    private static BufferedWriter writer;
    private static long written;
    private static boolean full;
    private static long appStartTime;
    private static long firstInstallTime;
    private static volatile boolean manual;

    static void init(Context context) {
        app = context.getApplicationContext();
        appStartTime = System.currentTimeMillis();
        try {
            PackageInfo info = app.getPackageManager().getPackageInfo(app.getPackageName(), 0);
            firstInstallTime = info.firstInstallTime;
        } catch (Exception e) {
            firstInstallTime = 0;
        }
        dir = new File(app.getFilesDir(), DIR);
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(new Date(appStartTime));
        File newFile = new File(dir, PREFIX + stamp + ".txt");
        IO.execute(() -> {
            closeWriter();
            full = false;
            sessionFile = newFile;
            removeOldFiles();
        });
    }

    static File dir(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), DIR);
    }

    // ----- state -----------------------------------------------------------------------------

    static DebugPolicy.Reason reason() {
        if (app == null) return DebugPolicy.Reason.NONE;
        return DebugPolicy.reason(System.currentTimeMillis(), firstInstallTime, appStartTime,
                Prefs.debugMinutes(app), Prefs.debugPermanent(app), manual);
    }

    static boolean isActive() {
        return reason() != DebugPolicy.Reason.NONE;
    }

    static boolean isManual() {
        return manual;
    }

    static void setManual(boolean on) {
        if (on) {
            manual = true;
            i("Log", "Logging switched on manually");
        } else {
            i("Log", "Manual logging switched off");
            manual = false;
        }
    }

    static long firstInstallWindowEnd() {
        return firstInstallTime + DebugPolicy.FIRST_INSTALL_WINDOW_MS;
    }

    static long afterStartWindowEnd() {
        return DebugPolicy.afterStartEnd(appStartTime, app == null ? 0 : Prefs.debugMinutes(app));
    }

    static File currentFile() {
        return sessionFile;
    }

    // ----- writing ---------------------------------------------------------------------------

    static void i(String tag, String message) {
        log('I', tag, message, null);
    }

    static void w(String tag, String message) {
        log('W', tag, message, null);
    }

    static void e(String tag, String message, Throwable error) {
        log('E', tag, message, error);
    }

    private static void log(char level, String tag, String message, Throwable error) {
        if (!isActive()) return;
        final long time = System.currentTimeMillis();
        final String thread = Thread.currentThread().getName();
        IO.execute(() -> write(time, level, thread, tag, message, error));
    }

    private static void write(long time, char level, String thread, String tag, String message, Throwable error) {
        if (full) return;
        try {
            if (writer == null) open();
            StringBuilder line = new StringBuilder(128);
            line.append(new SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT).format(new Date(time)))
                    .append(' ').append(level).append(" [").append(thread).append("] ")
                    .append(tag).append(": ").append(message).append('\n');
            if (error != null) {
                StringWriter trace = new StringWriter();
                error.printStackTrace(new PrintWriter(trace));
                line.append(trace).append('\n');
            }
            String text = line.toString();
            written += text.getBytes(StandardCharsets.UTF_8).length;
            writer.write(text);
            if (written > MAX_FILE_BYTES) {
                writer.write("… log file reached 5 MB, further entries are skipped for this app start.\n");
                full = true;
            }
            writer.flush();
        } catch (Exception ignored) {
            // Logging must never disturb the app.
        }
    }

    private static void open() throws Exception {
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("log folder");
        boolean isNew = !sessionFile.exists();
        writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(sessionFile, true), StandardCharsets.UTF_8));
        written = sessionFile.length();
        if (isNew) writer.write(header());
    }

    private static String header() {
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT);
        return "==== " + app.getString(R.string.app_name) + " – debug log ====\n"
                + "Version: " + BuildConfig.VERSION_NAME + " (" + BuildConfig.VERSION_CODE + "), edition: " + BuildConfig.FLAVOR
                + ", build: " + BuildConfig.BUILD_TYPE + "\n"
                + "Package: " + app.getPackageName() + "\n"
                + "Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "Device: " + Build.MANUFACTURER + " " + Build.MODEL + ", ABI: " + Arrays.toString(Build.SUPPORTED_ABIS) + "\n"
                + "Max. memory: " + (Runtime.getRuntime().maxMemory() / (1024 * 1024)) + " MB\n"
                + "Interface language: " + Prefs.language(app) + "\n"
                + "App start: " + fmt.format(new Date(appStartTime)) + "\n"
                + "First installation: " + (firstInstallTime > 0 ? fmt.format(new Date(firstInstallTime)) : "unknown") + "\n"
                + "Logging reason: " + reason() + ", minutes after start: " + Prefs.debugMinutes(app)
                + ", permanent: " + Prefs.debugPermanent(app) + "\n"
                + "==================================================\n";
    }

    /** Waits briefly until all queued entries are written (used before the app exits). */
    static void flush() {
        try {
            IO.submit(() -> { }).get(1, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            // best effort
        }
    }

    // ----- files -----------------------------------------------------------------------------

    /** Log files, newest first. */
    static List<File> files(Context context) {
        File[] found = dir(context).listFiles((d, name) -> name.endsWith(".txt"));
        List<File> list = new ArrayList<>();
        if (found != null) list.addAll(Arrays.asList(found));
        list.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return list;
    }

    static void deleteAll(Context context) {
        try {
            IO.submit(() -> {
                closeWriter();
                for (File f : files(context)) //noinspection ResultOfMethodCallIgnored
                    f.delete();
                full = false;
            }).get(2, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            // best effort
        }
    }

    private static void closeWriter() {
        try {
            if (writer != null) writer.close();
        } catch (Exception ignored) {
            // ignore
        }
        writer = null;
        written = 0;
    }

    private static void removeOldFiles() {
        List<File> list = files(app);
        for (int i = MAX_FILES; i < list.size(); i++) //noinspection ResultOfMethodCallIgnored
            list.get(i).delete();
    }
}
