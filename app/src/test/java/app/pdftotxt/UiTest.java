package app.pdftotxt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.pdmodel.PDPage;
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream;
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Screen and conversion checks on the JVM; also writes screenshots to app/build/shots when SHOTS is set. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class UiTest {
    private Application app;
    private final ConversionState state = ConversionState.INSTANCE;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        resetState();
    }

    @After
    public void tearDown() {
        resetState();
    }

    private void resetState() {
        state.running = false;
        state.searching = false;
        state.cancelling = false;
        state.cancelRequested.set(false);
        state.resetAll();
    }

    private void setLanguage(String tag, boolean chosen) {
        app.getSharedPreferences("settings", 0).edit().putString("language", tag).putBoolean("language_chosen", chosen).commit();
    }

    // ----- helpers ---------------------------------------------------------------------------

    private static void shot(Activity activity, String name) throws Exception {
        ShadowLooper.idleMainLooper();
        if (System.getenv("SHOTS") == null) return;
        View root = activity.getWindow().getDecorView();
        int width = activity.getResources().getDisplayMetrics().widthPixels;
        int height = activity.getResources().getDisplayMetrics().heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bitmap));
        File dir = new File("build/shots");
        //noinspection ResultOfMethodCallIgnored
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, BuildConfig.FLAVOR + "_" + name + ".png"))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static <T extends View> List<T> find(View root, Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(root, type, found);
        return found;
    }

    private static <T extends View> void collect(View view, Class<T> type, List<T> found) {
        if (type.isInstance(view)) found.add(type.cast(view));
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collect(group.getChildAt(i), type, found);
        }
    }

    private static Button button(Activity activity, int text) {
        String label = activity.getString(text);
        for (Button b : find(activity.getWindow().getDecorView(), Button.class)) {
            if (b.getText().toString().equals(label)) return b;
        }
        fail("button not found: " + label);
        return null;
    }

    private static boolean hasText(Activity activity, String text) {
        for (TextView t : find(activity.getWindow().getDecorView(), TextView.class)) {
            if (t.getText().toString().contains(text)) return true;
        }
        return false;
    }

    private MainActivity startMain() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        return controller.get();
    }

    // ----- first start / language ---------------------------------------------------------------

    @Test
    public void firstStartFollowsEdition() throws Exception {
        app.getSharedPreferences("settings", 0).edit().clear().commit();
        MainActivity main = startMain();
        if (BuildConfig.LANGUAGE_PICKER_ON_FIRST_START) {
            // GitHub edition: English by default and the language selection comes first
            assertEquals("en", Prefs.language(app));
            Intent next = shadowOf(main).getNextStartedActivity();
            assertNotNull(next);
            assertEquals(LanguageActivity.class.getName(), next.getComponent().getClassName());
            assertTrue(main.isFinishing());
            LanguageActivity picker = Robolectric.buildActivity(LanguageActivity.class).setup().get();
            assertTrue(hasText(picker, "Choose language"));
            assertEquals(11, find(picker.getWindow().getDecorView(), RadioButton.class).size());
            shot(picker, "01_language_picker_en");
            button(picker, R.string.continue_button).performClick();
            assertTrue(Prefs.languageChosen(app));
        } else {
            // private edition: German by default, no language selection
            assertEquals("de", Prefs.language(app));
            assertFalse(main.isFinishing());
            assertTrue(hasText(main, "Eingangsordner auswählen"));
        }
    }

    @Test
    public void mainScreen() throws Exception {
        setLanguage(BuildConfig.DEFAULT_LANGUAGE, true);
        MainActivity main = startMain();
        assertTrue(hasText(main, "PDF → TXT"));
        assertNotNull(button(main, R.string.reset));
        assertNotNull(button(main, R.string.exit));
        assertFalse(button(main, R.string.start).isEnabled());
        shot(main, "02_main_" + BuildConfig.DEFAULT_LANGUAGE);
    }

    @Test
    public void progressShowsPercentElapsedAndRemaining() throws Exception {
        setLanguage("de", true);
        MainActivity main = startMain();
        state.selectedFiles.add(Uri.parse("content://test/a.pdf"));
        state.outputFolder = Uri.parse("content://test/tree/primary%3AText");
        state.begin(new ConversionState.Job(false, null, new ArrayList<>(state.selectedFiles), state.outputFolder));
        state.searching = false;
        state.fileCount = 5;
        state.fileIndex = 1;
        state.fileName = "Beispiel.pdf";
        state.page = 12;
        state.pageCount = 40;
        state.fraction = 0.42;
        state.startTime = SystemClock.elapsedRealtime() - 63_000;
        state.results.add("✓ Erste.pdf → Erste.txt");
        state.changed();
        ShadowLooper.idleMainLooper();
        assertTrue(hasText(main, "42 %"));
        assertTrue(hasText(main, "Vergangen: 1:03"));
        assertTrue(hasText(main, "Restzeit: ca. 1:27"));
        assertTrue(hasText(main, "Datei 2 von 5: Beispiel.pdf"));
        assertTrue(hasText(main, "Seite 12 von 40"));
        assertFalse(button(main, R.string.reset).isEnabled());
        shot(main, "03_main_running_de");
    }

    @Test
    public void resetClearsInputsAndResults() {
        setLanguage("de", true);
        MainActivity main = startMain();
        state.selectedFiles.add(Uri.parse("content://test/a.pdf"));
        state.outputFolder = Uri.parse("content://test/tree/primary%3AText");
        state.hasRun = true;
        state.finalMessage = "Fertig.";
        state.results.add("✓ a.pdf → a.txt");
        state.changed();
        assertTrue(button(main, R.string.start).isEnabled());
        button(main, R.string.reset).performClick();
        assertTrue(state.selectedFiles.isEmpty());
        assertEquals(null, state.outputFolder);
        assertTrue(state.results.isEmpty());
        assertFalse(button(main, R.string.start).isEnabled());
        assertTrue(hasText(main, "Noch keine PDF-Dateien gewählt"));
    }

    @Test
    public void settingsLanguageListIsCollapsedAndSwitchesLanguage() throws Exception {
        setLanguage("de", true);
        SettingsActivity settings = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        RadioGroup languages = find(settings.getWindow().getDecorView(), RadioGroup.class).get(0);
        assertEquals(View.GONE, languages.getVisibility());
        assertEquals(11, languages.getChildCount());
        shot(settings, "04_settings_collapsed_de");
        Button toggle = null;
        for (Button b : find(settings.getWindow().getDecorView(), Button.class)) {
            if (b.getText().toString().startsWith("Sprache: Deutsch")) toggle = b;
        }
        assertNotNull(toggle);
        toggle.performClick();
        assertEquals(View.VISIBLE, languages.getVisibility());
        shot(settings, "05_settings_expanded_de");
        ((RadioButton) languages.getChildAt(5)).setChecked(true); // Français
        assertEquals("fr", Prefs.language(app));
    }

    @Test
    public void otherLanguagesRender() throws Exception {
        for (String tag : new String[]{"fr", "ar", "zh"}) {
            setLanguage(tag, true);
            MainActivity main = startMain();
            assertTrue(hasText(main, main.getString(R.string.pick_folder)));
            if (tag.equals("ar")) {
                assertEquals(View.LAYOUT_DIRECTION_RTL, main.getResources().getConfiguration().getLayoutDirection());
            }
            shot(main, "06_main_" + tag);
        }
    }

    // ----- debug log ---------------------------------------------------------------------------

    @Test
    public void debugLogWritesTxtFile() throws Exception {
        setLanguage("de", true);
        DebugLog.setManual(true);
        DebugLog.i("Test", "hello log");
        DebugLog.flush();
        List<File> files = DebugLog.files(app);
        assertFalse(files.isEmpty());
        String text = new String(Files.readAllBytes(files.get(0).toPath()), StandardCharsets.UTF_8);
        assertTrue(text.contains("debug log"));
        assertTrue(text.contains("Version: " + BuildConfig.VERSION_NAME));
        assertTrue(text.contains("hello log"));
        LogActivity logs = Robolectric.buildActivity(LogActivity.class).setup().get();
        assertTrue(hasText(logs, files.get(0).getName()));
        shot(logs, "07_logs_de");
        SettingsActivity settings = Robolectric.buildActivity(SettingsActivity.class).setup().get();
        assertTrue(hasText(settings, "Protokollierung ist jetzt aktiv."));
        DebugLog.setManual(false);
    }

    // ----- PDF text extraction -----------------------------------------------------------------

    private File makePdf(int pages) throws Exception {
        File file = File.createTempFile("test", ".pdf", app.getCacheDir());
        try (PDDocument document = new PDDocument()) {
            for (int i = 1; i <= pages; i++) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(PDType1Font.HELVETICA, 14);
                    content.newLineAtOffset(72, 700);
                    content.showText("Sample text on page " + i);
                    content.endText();
                }
            }
            document.save(file);
        }
        return file;
    }

    @Test
    public void extractsTextPageByPage() throws Exception {
        File pdf = makePdf(3);
        List<Integer> reported = new ArrayList<>();
        String text = PdfText.extract(pdf, app.getCacheDir(), new AtomicBoolean(false), (done, count) -> {
            assertEquals(3, count);
            reported.add(done);
        });
        assertTrue(text.contains("Sample text on page 1"));
        assertTrue(text.contains("Sample text on page 3"));
        assertEquals(List.of(0, 1, 2, 3), reported);
    }

    @Test
    public void cancelStopsBetweenPages() throws Exception {
        File pdf = makePdf(5);
        AtomicBoolean cancel = new AtomicBoolean(false);
        List<Integer> reported = new ArrayList<>();
        try {
            PdfText.extract(pdf, app.getCacheDir(), cancel, (done, count) -> {
                reported.add(done);
                if (done == 2) cancel.set(true);
            });
            fail("should have been cancelled");
        } catch (PdfText.CancelledException expected) {
            assertEquals(List.of(0, 1, 2), reported);
        }
    }
}
