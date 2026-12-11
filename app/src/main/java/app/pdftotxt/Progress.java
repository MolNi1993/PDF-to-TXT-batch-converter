package app.pdftotxt;

import java.util.Locale;

/** Progress, elapsed time and remaining-time estimate. Pure Java so it can be unit-tested. */
public final class Progress {
    private Progress() { }

    /** Share of a file's work spent on copying it into the app cache; the rest is reading its pages. */
    public static final double COPY_SHARE = 0.10;

    /**
     * Weights of the files for the overall progress. Files are weighted by size; files of unknown
     * size count like the average known file (or equally if no size is known).
     */
    public static double[] weights(long[] sizes) {
        double[] weights = new double[sizes.length];
        long knownTotal = 0;
        int known = 0;
        for (long size : sizes) {
            if (size > 0) {
                knownTotal += size;
                known++;
            }
        }
        double fallback = known == 0 ? 1.0 : (double) knownTotal / known;
        for (int i = 0; i < sizes.length; i++) weights[i] = sizes[i] > 0 ? sizes[i] : fallback;
        return weights;
    }

    /** Progress inside one file: copying counts for {@link #COPY_SHARE}, reading the pages for the rest. */
    public static double fileFraction(double copyFraction, int pagesDone, int pageCount) {
        double copy = clamp(copyFraction);
        double pages = pageCount <= 0 ? 0 : clamp((double) pagesDone / pageCount);
        return COPY_SHARE * copy + (1 - COPY_SHARE) * pages;
    }

    /** Overall progress (0…1) when files before {@code index} are done and file {@code index} is at {@code fileFraction}. */
    public static double overall(double[] weights, int index, double fileFraction) {
        double total = 0;
        for (double w : weights) total += w;
        if (total <= 0) return 0;
        double done = 0;
        for (int i = 0; i < index && i < weights.length; i++) done += weights[i];
        if (index >= 0 && index < weights.length) done += weights[index] * clamp(fileFraction);
        return clamp(done / total);
    }

    /** Estimated remaining milliseconds, or -1 while there is not enough data for an estimate. */
    public static long remainingMs(long elapsedMs, double fraction) {
        if (fraction >= 1) return 0;
        if (fraction < 0.005 || elapsedMs < 1500) return -1;
        return Math.round(elapsedMs * (1 - fraction) / fraction);
    }

    public static int percent(double fraction) {
        return (int) Math.floor(clamp(fraction) * 100);
    }

    /** "m:ss" below one hour, otherwise "h:mm:ss". */
    public static String formatDuration(long ms) {
        long seconds = Math.max(0, (ms + 500) / 1000);
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        return h > 0
                ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
                : String.format(Locale.ROOT, "%d:%02d", m, s);
    }

    private static double clamp(double value) {
        if (Double.isNaN(value) || value < 0) return 0;
        return Math.min(1, value);
    }
}
