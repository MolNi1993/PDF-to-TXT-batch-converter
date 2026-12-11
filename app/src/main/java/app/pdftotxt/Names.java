package app.pdftotxt;

import java.util.Collection;

/** File names of the TXT files. */
public final class Names {
    private Names() { }

    /** Fallback base name for PDFs whose name is empty after cleaning. */
    public static final String FALLBACK = "document";

    /** "Report.pdf" → "Report.txt"; if that exists → "Report (2).txt", "Report (3).txt", … */
    public static String uniqueTxtName(String pdfName, Collection<String> existing) {
        String base = pdfName == null ? "" : pdfName.replaceFirst("(?i)\\.pdf$", "")
                .replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (base.isEmpty() || base.equals(".") || base.equals("..")) base = FALLBACK;
        String candidate = base + ".txt";
        int suffix = 2;
        while (containsIgnoreCase(existing, candidate)) candidate = base + " (" + suffix++ + ").txt";
        return candidate;
    }

    static boolean containsIgnoreCase(Collection<String> names, String candidate) {
        for (String name : names) if (candidate.equalsIgnoreCase(name)) return true;
        return false;
    }
}
