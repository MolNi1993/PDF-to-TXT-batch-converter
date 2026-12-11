package app.pdftotxt;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CoreTest {
    private static final long MIN = 60_000L;
    private static final long HOUR = 60 * MIN;

    // ----- 1.1 progress, elapsed time, remaining time -------------------------------------------

    @Test
    public void durationFormat() {
        assertEquals("0:00", Progress.formatDuration(0));
        assertEquals("0:05", Progress.formatDuration(4_600));
        assertEquals("1:05", Progress.formatDuration(65_000));
        assertEquals("59:59", Progress.formatDuration(3_599_000));
        assertEquals("1:00:00", Progress.formatDuration(3_600_000));
        assertEquals("6:03:09", Progress.formatDuration(6 * HOUR + 3 * MIN + 9_000));
    }

    @Test
    public void remainingTime() {
        assertEquals(-1, Progress.remainingMs(1_000, 0.5));      // too early
        assertEquals(-1, Progress.remainingMs(60_000, 0.001));   // too little progress
        assertEquals(10_000, Progress.remainingMs(10_000, 0.5));
        assertEquals(30_000, Progress.remainingMs(10_000, 0.25));
        assertEquals(0, Progress.remainingMs(10_000, 1));
    }

    @Test
    public void weightsBySize() {
        assertArrayEquals(new double[]{100, 300}, Progress.weights(new long[]{100, 300}), 1e-9);
        // unknown sizes count like the average known file
        assertArrayEquals(new double[]{100, 300, 200}, Progress.weights(new long[]{100, 300, 0}), 1e-9);
        assertArrayEquals(new double[]{1, 1}, Progress.weights(new long[]{0, 0}), 1e-9);
    }

    @Test
    public void overallProgress() {
        double[] w = {100, 300};
        assertEquals(0, Progress.overall(w, 0, 0), 1e-9);
        assertEquals(0.25, Progress.overall(w, 0, 1), 1e-9);
        assertEquals(0.625, Progress.overall(w, 1, 0.5), 1e-9);
        assertEquals(1, Progress.overall(w, 1, 1), 1e-9);
        assertEquals(1, Progress.overall(w, 2, 0), 1e-9);
    }

    @Test
    public void fileProgressCountsPages() {
        assertEquals(0, Progress.fileFraction(0, 0, 0), 1e-9);
        assertEquals(0.1, Progress.fileFraction(1, 0, 10), 1e-9);
        assertEquals(0.55, Progress.fileFraction(1, 5, 10), 1e-9);
        assertEquals(1, Progress.fileFraction(1, 10, 10), 1e-9);
        assertEquals(42, Progress.percent(0.429));
        assertEquals(100, Progress.percent(1.2));
    }

    // ----- 1.2 debug log rules -------------------------------------------------------------------

    @Test
    public void debugLogFirst24HoursAfterInstallation() {
        long install = 1_000_000_000L;
        long start = install + 5 * HOUR;
        assertEquals(DebugPolicy.Reason.FIRST_INSTALL, DebugPolicy.reason(start + 2 * HOUR, install, start, 1, false, false));
        assertEquals(DebugPolicy.Reason.FIRST_INSTALL, DebugPolicy.reason(install + 24 * HOUR - 1, install, start, 1, false, false));
        assertEquals(DebugPolicy.Reason.NONE, DebugPolicy.reason(install + 24 * HOUR, install, start, 1, false, false));
    }

    @Test
    public void debugLogFirstMinuteAfterStart() {
        long install = 0;
        long start = 50 * HOUR;
        assertEquals(DebugPolicy.Reason.AFTER_START, DebugPolicy.reason(start + 59_999, install, start, 1, false, false));
        assertEquals(DebugPolicy.Reason.NONE, DebugPolicy.reason(start + MIN, install, start, 1, false, false));
        assertEquals(DebugPolicy.Reason.AFTER_START, DebugPolicy.reason(start + 9 * MIN, install, start, 10, false, false));
        assertEquals(DebugPolicy.Reason.NONE, DebugPolicy.reason(start + 1, install, start, 0, false, false));
    }

    @Test
    public void debugLogManualAndPermanent() {
        long start = 50 * HOUR;
        assertEquals(DebugPolicy.Reason.PERMANENT, DebugPolicy.reason(start + 999 * HOUR, 1, start, 1, true, false));
        assertEquals(DebugPolicy.Reason.MANUAL, DebugPolicy.reason(start + 999 * HOUR, 1, start, 1, false, true));
    }

    @Test
    public void minutesField() {
        assertEquals(1, DebugPolicy.parseMinutes("1"));
        assertEquals(0, DebugPolicy.parseMinutes(" 0 "));
        assertEquals(100_000, DebugPolicy.parseMinutes("100000"));
        assertEquals(-1, DebugPolicy.parseMinutes("100001"));
        assertEquals(-1, DebugPolicy.parseMinutes(""));
        assertEquals(-1, DebugPolicy.parseMinutes("-5"));
        assertEquals(-1, DebugPolicy.parseMinutes("1.5"));
        assertEquals(-1, DebugPolicy.parseMinutes(null));
    }

    // ----- 1.3 languages -------------------------------------------------------------------------

    @Test
    public void elevenLanguagesInRequestedOrder() {
        assertEquals(Arrays.asList("de", "en", "zh", "hi", "es", "fr", "ar", "bn", "pt", "ru", "ur"), Arrays.asList(Languages.TAGS));
        assertEquals(11, Languages.NATIVE_NAMES.length);
        assertTrue(Languages.isRightToLeft("ar"));
        assertTrue(Languages.isRightToLeft("ur"));
        assertFalse(Languages.isRightToLeft("de"));
        assertFalse(Languages.isSupported("lb"));
        assertEquals("Deutsch", Languages.nativeName("de"));
    }

    // ----- output names --------------------------------------------------------------------------

    @Test
    public void uniqueTxtNames() {
        List<String> existing = new ArrayList<>(Arrays.asList("Report.txt", "report (2).TXT"));
        assertEquals("Report (3).txt", Names.uniqueTxtName("Report.pdf", existing));
        assertEquals("Other.txt", Names.uniqueTxtName("Other.PDF", existing));
        assertEquals("a_b_c.txt", Names.uniqueTxtName("a/b:c.pdf", existing));
        assertEquals("document.txt", Names.uniqueTxtName(".pdf", existing));
        assertEquals("document.txt", Names.uniqueTxtName(null, existing));
    }
}
