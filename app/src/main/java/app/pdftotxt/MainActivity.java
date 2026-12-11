package app.pdftotxt;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.UriPermission;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;

public class MainActivity extends BaseActivity implements ConversionState.Listener {
    private static final String TAG = "Main";
    private static final int PICK_FILES = 1;
    private static final int PICK_INPUT_FOLDER = 2;
    private static final int PICK_OUTPUT_FOLDER = 3;
    private static final int ASK_NOTIFICATIONS = 4;
    private static final int MENU_SETTINGS = 1;
    private static final int MENU_LOG = 2;
    private static final int MENU_ABOUT = 3;

    private final ConversionState state = ConversionState.INSTANCE;

    private TextView sourceText;
    private TextView outputText;
    private TextView statusText;
    private TextView percentText;
    private TextView timeText;
    private TextView logText;
    private LinearLayout progressPanel;
    private ProgressBar progress;
    private Button filesButton;
    private Button folderButton;
    private Button outputButton;
    private Button convertButton;
    private Button cancelButton;
    private Button resetButton;
    private int shownResults = -1;
    private boolean exiting;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            renderProgress();
            if (state.running) main.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (BuildConfig.LANGUAGE_PICKER_ON_FIRST_START && !Prefs.languageChosen(this)) {
            DebugLog.i(TAG, "First start – showing language selection");
            startActivity(new Intent(this, LanguageActivity.class));
            finish();
            return;
        }
        buildUi();
        DebugLog.i(TAG, "Main screen created (" + (savedInstanceState == null ? "new" : "restored") + ")");
    }

    private void buildUi() {
        LinearLayout content = column();
        ImageButton menuButton = iconButton(R.drawable.ic_more, getString(R.string.menu), null);
        menuButton.setOnClickListener(this::showMenu);
        header(content, "PDF → TXT", false, menuButton);
        TextView subtitle = label(getString(R.string.subtitle), 15, MUTED, false);
        subtitle.setPadding(0, dp(4), 0, dp(20));
        content.addView(subtitle);

        LinearLayout sourceCard = card(content);
        section(sourceCard, getString(R.string.sec_input));
        sourceText = label("", 15, INK, false);
        sourceText.setPadding(0, dp(12), 0, dp(12));
        sourceCard.addView(sourceText);
        filesButton = button(getString(R.string.pick_files), sourceCard, () -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            pick(intent, PICK_FILES);
        });
        folderButton = button(getString(R.string.pick_folder), sourceCard,
                () -> pick(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_INPUT_FOLDER));

        LinearLayout outputCard = card(content);
        section(outputCard, getString(R.string.sec_output));
        outputText = label("", 15, INK, false);
        outputText.setPadding(0, dp(12), 0, dp(12));
        outputCard.addView(outputText);
        outputButton = button(getString(R.string.pick_output), outputCard,
                () -> pick(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), PICK_OUTPUT_FOLDER));

        LinearLayout actionCard = card(content);
        section(actionCard, getString(R.string.sec_convert));
        convertButton = primaryButton(getString(R.string.start), actionCard, this::startConversion);
        cancelButton = button(getString(R.string.cancel), actionCard, this::cancelConversion);

        progressPanel = new LinearLayout(this);
        progressPanel.setOrientation(LinearLayout.VERTICAL);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(-1, dp(10));
        barParams.topMargin = dp(16);
        progressPanel.addView(progress, barParams);
        percentText = label("", 22, INK, true);
        percentText.setPadding(0, dp(8), 0, 0);
        progressPanel.addView(percentText);
        timeText = label("", 14, MUTED, false);
        progressPanel.addView(timeText);
        actionCard.addView(progressPanel);

        statusText = label("", 15, INK, false);
        statusText.setPadding(0, dp(12), 0, 0);
        actionCard.addView(statusText);

        LinearLayout logCard = card(content);
        section(logCard, getString(R.string.sec_result));
        logText = label("", 14, MUTED, false);
        logText.setPadding(0, dp(12), 0, 0);
        logText.setTextIsSelectable(true);
        logCard.addView(logText);

        TextView hint = label(getString(R.string.hint), 13, MUTED, false);
        hint.setPadding(dp(4), dp(4), dp(4), 0);
        content.addView(hint);

        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(Color.WHITE);
        bottomBar.setElevation(dp(8));
        bottomBar.setPadding(dp(12), dp(6), dp(12), dp(6));
        resetButton = button(getString(R.string.reset), null, this::resetInputs);
        Button exitButton = button(getString(R.string.exit), null, this::exitApp);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, -2, 1);
        half.setMargins(dp(4), 0, dp(4), 0);
        bottomBar.addView(resetButton, half);
        bottomBar.addView(exitButton, new LinearLayout.LayoutParams(half));

        screen(content, bottomBar);
    }

    // ----- lifecycle -------------------------------------------------------------------------

    @Override
    protected void onStart() {
        super.onStart();
        if (statusText == null) return;
        state.screenVisible = true;
        state.addListener(this);
        shownResults = -1;
        render();
    }

    @Override
    protected void onStop() {
        state.screenVisible = false;
        state.removeListener(this);
        main.removeCallbacks(ticker);
        super.onStop();
    }

    @Override
    public void onConversionChanged() {
        render();
    }

    // ----- rendering -------------------------------------------------------------------------

    private void render() {
        boolean running = state.running;
        if (state.folderMode) {
            sourceText.setText(state.inputFolder == null ? getString(R.string.no_input_folder)
                    : getString(R.string.input_folder, folderName(state.inputFolder)));
        } else {
            sourceText.setText(state.selectedFiles.isEmpty() ? getString(R.string.no_files)
                    : getString(R.string.files_selected, state.selectedFiles.size()));
        }
        outputText.setText(state.outputFolder == null ? getString(R.string.no_output)
                : getString(R.string.output_folder, folderName(state.outputFolder)));

        filesButton.setEnabled(!running);
        folderButton.setEnabled(!running);
        outputButton.setEnabled(!running);
        resetButton.setEnabled(!running);
        convertButton.setEnabled(!running && state.inputsComplete());
        cancelButton.setVisibility(running ? View.VISIBLE : View.GONE);
        cancelButton.setEnabled(running && !state.cancelling);

        if (running) {
            if (state.cancelling) statusText.setText(R.string.cancel_requested);
            else if (state.searching) statusText.setText(R.string.searching);
            else {
                String line = getString(R.string.processing, state.fileIndex + 1, state.fileCount, state.fileName);
                if (state.pageCount > 0) line += "\n" + getString(R.string.page, state.page, state.pageCount);
                else line += "\n" + getString(R.string.reading_file);
                statusText.setText(line);
            }
        } else {
            statusText.setText(state.finalMessage != null ? state.finalMessage : getString(R.string.ready));
        }

        renderResults();
        renderProgress();
        main.removeCallbacks(ticker);
        if (running) main.postDelayed(ticker, 1000);
    }

    private void renderProgress() {
        if (progressPanel == null) return;
        if (!state.hasRun) {
            progressPanel.setVisibility(View.GONE);
            return;
        }
        progressPanel.setVisibility(View.VISIBLE);
        progress.setIndeterminate(state.running && state.searching);
        progress.setProgress((int) Math.round(state.fraction * 1000));
        percentText.setText(Ui.percent(this, Progress.percent(state.fraction)));
        long elapsed = state.elapsedMs();
        String times = getString(R.string.elapsed, Progress.formatDuration(elapsed));
        if (state.running) {
            long remaining = Progress.remainingMs(elapsed, state.fraction);
            times += "\n" + (remaining < 0 ? getString(R.string.remaining_unknown)
                    : getString(R.string.remaining, Progress.formatDuration(remaining)));
        }
        timeText.setText(times);
    }

    private void renderResults() {
        int count = state.results.size();
        if (count == 0) {
            boolean placeholder = !state.running && state.finalMessage == null;
            logText.setTextColor(MUTED);
            logText.setText(placeholder ? getString(R.string.result_placeholder) : "");
            shownResults = 0;
            return;
        }
        if (shownResults <= 0 || shownResults > count) {
            logText.setText("");
            logText.setTextColor(INK);
            shownResults = 0;
        }
        StringBuilder add = new StringBuilder();
        for (int i = shownResults; i < count; i++) add.append(state.results.get(i)).append('\n');
        logText.append(add);
        shownResults = count;
    }

    private static String folderName(Uri tree) {
        String segment = tree.getLastPathSegment();
        if (segment == null) return tree.toString();
        int colon = segment.lastIndexOf(':');
        String path = colon >= 0 ? segment.substring(colon + 1) : segment;
        return path.isEmpty() ? segment : path;
    }

    // ----- inputs ----------------------------------------------------------------------------

    private void pick(Intent intent, int request) {
        try {
            startActivityForResult(intent, request);
        } catch (Exception e) {
            DebugLog.e(TAG, "No file picker available", e);
            Toast.makeText(this, e.getClass().getSimpleName(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) {
            DebugLog.i(TAG, "Picker " + requestCode + " closed without selection");
            return;
        }
        if (requestCode == PICK_FILES) {
            ArrayList<Uri> picked = new ArrayList<>();
            if (data.getClipData() != null) {
                for (int i = 0; i < data.getClipData().getItemCount(); i++) {
                    Uri uri = data.getClipData().getItemAt(i).getUri();
                    if (!picked.contains(uri)) picked.add(uri);
                }
            } else if (data.getData() != null) {
                picked.add(data.getData());
            }
            state.selectedFiles.clear();
            state.selectedFiles.addAll(picked);
            Uri oldFolder = state.inputFolder;
            state.inputFolder = null;
            state.folderMode = false;
            releaseIfUnused(oldFolder);
            DebugLog.i(TAG, "PDF files selected: " + picked.size());
        } else if (requestCode == PICK_INPUT_FOLDER && data.getData() != null) {
            Uri oldFolder = state.inputFolder;
            state.inputFolder = data.getData();
            state.selectedFiles.clear();
            state.folderMode = true;
            persistTreeGrant(data);
            releaseIfUnused(oldFolder);
            DebugLog.i(TAG, "Input folder selected: " + folderName(state.inputFolder));
        } else if (requestCode == PICK_OUTPUT_FOLDER && data.getData() != null) {
            Uri oldFolder = state.outputFolder;
            state.outputFolder = data.getData();
            persistTreeGrant(data);
            releaseIfUnused(oldFolder);
            DebugLog.i(TAG, "Output folder selected: " + folderName(state.outputFolder));
        }
        state.changed();
    }

    /** Keeps access to the chosen folder while the app (and its background service) works with it. */
    private void persistTreeGrant(Intent data) {
        Uri uri = data.getData();
        if (uri == null) return;
        try {
            if ((data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0) {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            }
            if ((data.getFlags() & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) != 0) {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            }
        } catch (SecurityException e) {
            DebugLog.w(TAG, "Folder access could not be kept: " + e.getMessage());
        }
    }

    /** Gives back stored folder access that is no longer used. */
    private void releaseIfUnused(Uri uri) {
        if (uri == null || uri.equals(state.inputFolder) || uri.equals(state.outputFolder)) return;
        for (UriPermission permission : getContentResolver().getPersistedUriPermissions()) {
            if (!permission.getUri().equals(uri)) continue;
            try {
                if (permission.isReadPermission()) {
                    getContentResolver().releasePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                }
                if (permission.isWritePermission()) {
                    getContentResolver().releasePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                }
            } catch (SecurityException ignored) {
                // already released
            }
        }
    }

    // ----- actions ---------------------------------------------------------------------------

    private void startConversion() {
        if (state.running || !state.inputsComplete()) return;
        state.begin(new ConversionState.Job(state.folderMode, state.inputFolder,
                new ArrayList<>(state.selectedFiles), state.outputFolder));
        shownResults = -1;
        DebugLog.i(TAG, "Start pressed");
        askForNotificationsOnce();
        Intent intent = new Intent(this, ConversionService.class).setAction(ConversionService.ACTION_START);
        try {
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent);
            else startService(intent);
        } catch (RuntimeException e) {
            DebugLog.e(TAG, "Service could not be started", e);
            state.end(getString(R.string.err_start, e.getClass().getSimpleName()), false);
        }
    }

    private void cancelConversion() {
        if (!state.running) return;
        DebugLog.i(TAG, "Cancel pressed");
        state.cancelRequested.set(true);
        state.cancelling = true;
        state.changed();
        startService(new Intent(this, ConversionService.class).setAction(ConversionService.ACTION_CANCEL));
    }

    private void askForNotificationsOnce() {
        if (Build.VERSION.SDK_INT < 33 || Prefs.notificationsAsked(this)) return;
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return;
        Prefs.setNotificationsAsked(this);
        requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, ASK_NOTIFICATIONS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == ASK_NOTIFICATIONS) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            DebugLog.i(TAG, "Notification permission " + (granted ? "granted" : "denied"));
        }
    }

    /** "Reset" button: clears selected files and folders, progress and results. */
    private void resetInputs() {
        if (state.running) return;
        Uri input = state.inputFolder;
        Uri output = state.outputFolder;
        state.resetAll();
        releaseIfUnused(input);
        releaseIfUnused(output);
        shownResults = -1;
        render();
        DebugLog.i(TAG, "Inputs reset");
        Toast.makeText(this, R.string.reset_done, Toast.LENGTH_SHORT).show();
    }

    /** "Exit" button: stops a running conversion (after asking) and closes the app completely. */
    private void exitApp() {
        if (state.running) {
            new AlertDialog.Builder(this)
                    .setMessage(R.string.exit_running)
                    .setPositiveButton(R.string.exit, (dialog, which) -> shutdown())
                    .setNegativeButton(R.string.keep_running, null)
                    .show();
        } else {
            shutdown();
        }
    }

    private void shutdown() {
        if (exiting) return;
        exiting = true;
        DebugLog.i(TAG, "Exit pressed" + (state.running ? " – cancelling running conversion" : ""));
        if (state.running) state.cancelRequested.set(true);
        stopService(new Intent(this, ConversionService.class));
        finishAndRemoveTask();
        endProcessWhenIdle(0);
    }

    /** Waits up to 3 s for the conversion thread to stop, then ends the app process. */
    private void endProcessWhenIdle(int waitedMs) {
        if (state.running && waitedMs < 3000) {
            main.postDelayed(() -> endProcessWhenIdle(waitedMs + 100), 100);
            return;
        }
        DebugLog.i(TAG, "App process ends");
        DebugLog.flush();
        Process.killProcess(Process.myPid());
    }

    // ----- menu ------------------------------------------------------------------------------

    private void showMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, MENU_SETTINGS, 0, R.string.settings);
        menu.getMenu().add(0, MENU_LOG, 1, R.string.debug_log);
        menu.getMenu().add(0, MENU_ABOUT, 2, R.string.about);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_SETTINGS) {
                startActivity(new Intent(this, SettingsActivity.class));
            } else if (item.getItemId() == MENU_LOG) {
                startActivity(new Intent(this, LogActivity.class));
            } else if (item.getItemId() == MENU_ABOUT) {
                new AlertDialog.Builder(this)
                        .setTitle(getString(R.string.app_name))
                        .setMessage(getString(R.string.about_text, BuildConfig.VERSION_NAME))
                        .setPositiveButton(R.string.close, null)
                        .show();
            }
            return true;
        });
        menu.show();
    }
}
