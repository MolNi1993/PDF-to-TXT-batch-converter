package app.pdftotxt;

import android.app.Application;

import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;

import java.io.File;

public class App extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        DebugLog.init(this);
        DebugLog.i("App", "App started, language " + Prefs.language(this) + ", logging reason " + DebugLog.reason());
        PDFBoxResourceLoader.init(getApplicationContext());
        removeLeftoverTempFiles();
    }

    /** Temporary PDF copies can remain if the app was stopped during a conversion. */
    private void removeLeftoverTempFiles() {
        File[] files = getCacheDir().listFiles((dir, name) -> name.startsWith(ConversionService.TEMP_PREFIX));
        if (files == null) return;
        for (File file : files) {
            if (file.delete()) DebugLog.i("App", "Removed leftover temporary file " + file.getName());
        }
    }
}
