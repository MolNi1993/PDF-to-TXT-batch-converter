package app.pdftotxt;

import android.net.Uri;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * State shared by the screen and the background service. It survives screen rotation and leaving
 * the app (as long as Android keeps the app process). Only changed on the main thread, except
 * {@link #cancelRequested}.
 */
final class ConversionState {
    interface Listener {
        void onConversionChanged();
    }

    static final ConversionState INSTANCE = new ConversionState();

    private ConversionState() { }

    // ----- inputs (kept in memory only) ------------------------------------------------------
    final List<Uri> selectedFiles = new ArrayList<>();
    Uri inputFolder;
    Uri outputFolder;
    boolean folderMode;

    boolean inputsComplete() {
        return outputFolder != null && (folderMode ? inputFolder != null : !selectedFiles.isEmpty());
    }

    // ----- running job -----------------------------------------------------------------------
    static final class Job {
        final boolean useFolder;
        final Uri inputFolder;
        final List<Uri> files;
        final Uri outputFolder;

        Job(boolean useFolder, Uri inputFolder, List<Uri> files, Uri outputFolder) {
            this.useFolder = useFolder;
            this.inputFolder = inputFolder;
            this.files = files;
            this.outputFolder = outputFolder;
        }
    }

    Job job;
    final AtomicBoolean cancelRequested = new AtomicBoolean(false);
    boolean running;
    boolean searching;
    boolean cancelling;
    /** A job has run since the last reset; its progress and results are still shown. */
    boolean hasRun;
    long startTime;
    long endTime;
    double fraction;
    int fileIndex;
    int fileCount;
    int page;
    int pageCount;
    String fileName = "";
    final List<String> results = new ArrayList<>();
    String finalMessage;
    /** True while the main screen is visible (no "finished" notification needed then). */
    boolean screenVisible;

    void begin(Job newJob) {
        job = newJob;
        cancelRequested.set(false);
        running = true;
        searching = true;
        cancelling = false;
        hasRun = true;
        startTime = SystemClock.elapsedRealtime();
        endTime = 0;
        fraction = 0;
        fileIndex = 0;
        fileCount = 0;
        page = 0;
        pageCount = 0;
        fileName = "";
        results.clear();
        finalMessage = null;
        changed();
    }

    void end(String message, boolean complete) {
        running = false;
        searching = false;
        cancelling = false;
        job = null;
        endTime = SystemClock.elapsedRealtime();
        if (complete) fraction = 1;
        finalMessage = message;
        changed();
    }

    long elapsedMs() {
        if (startTime == 0) return 0;
        return (running ? SystemClock.elapsedRealtime() : endTime) - startTime;
    }

    /** Clears inputs, progress and results ("Reset" button). */
    void resetAll() {
        selectedFiles.clear();
        inputFolder = null;
        outputFolder = null;
        folderMode = false;
        hasRun = false;
        startTime = 0;
        endTime = 0;
        fraction = 0;
        results.clear();
        finalMessage = null;
        changed();
    }

    // ----- listeners -------------------------------------------------------------------------
    private final List<Listener> listeners = new ArrayList<>();

    void addListener(Listener listener) {
        if (!listeners.contains(listener)) listeners.add(listener);
    }

    void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    void changed() {
        for (Listener listener : new ArrayList<>(listeners)) listener.onConversionChanged();
    }
}
