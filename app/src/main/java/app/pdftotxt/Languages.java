package app.pdftotxt;

/** The eleven interface languages, in the order shown in the settings. */
public final class Languages {
    private Languages() { }

    /** Language tags; German is the default of the private edition, English of the GitHub edition. */
    public static final String[] TAGS = {"de", "en", "zh", "hi", "es", "fr", "ar", "bn", "pt", "ru", "ur"};

    /** Names of the languages written in the language itself. */
    public static final String[] NATIVE_NAMES = {
            "Deutsch", "English", "中文（普通话）", "हिन्दी", "Español", "Français",
            "العربية", "বাংলা", "Português", "Русский", "اردو"
    };

    public static int indexOf(String tag) {
        for (int i = 0; i < TAGS.length; i++) if (TAGS[i].equals(tag)) return i;
        return -1;
    }

    public static boolean isSupported(String tag) {
        return indexOf(tag) >= 0;
    }

    public static String nativeName(String tag) {
        int index = indexOf(tag);
        return index < 0 ? tag : NATIVE_NAMES[index];
    }

    public static boolean isRightToLeft(String tag) {
        return "ar".equals(tag) || "ur".equals(tag);
    }
}
