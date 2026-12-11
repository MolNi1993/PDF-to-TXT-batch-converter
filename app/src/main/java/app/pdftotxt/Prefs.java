package app.pdftotxt;

import android.content.Context;
import android.content.SharedPreferences;

/** Stored settings. Nothing personal is stored; folder choices are kept only in memory. */
final class Prefs {
    private Prefs() { }

    private static final String FILE = "settings";
    private static final String LANGUAGE = "language";
    private static final String LANGUAGE_CHOSEN = "language_chosen";
    private static final String DEBUG_MINUTES = "debug_minutes";
    private static final String DEBUG_PERMANENT = "debug_permanent";
    private static final String NOTIFICATIONS_ASKED = "notifications_asked";

    private static SharedPreferences get(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static String language(Context context) {
        String tag = get(context).getString(LANGUAGE, BuildConfig.DEFAULT_LANGUAGE);
        return Languages.isSupported(tag) ? tag : BuildConfig.DEFAULT_LANGUAGE;
    }

    static void setLanguage(Context context, String tag) {
        get(context).edit().putString(LANGUAGE, tag).apply();
    }

    static boolean languageChosen(Context context) {
        return get(context).getBoolean(LANGUAGE_CHOSEN, false);
    }

    static void setLanguageChosen(Context context) {
        get(context).edit().putBoolean(LANGUAGE_CHOSEN, true).apply();
    }

    static int debugMinutes(Context context) {
        return get(context).getInt(DEBUG_MINUTES, DebugPolicy.DEFAULT_MINUTES);
    }

    static void setDebugMinutes(Context context, int minutes) {
        get(context).edit().putInt(DEBUG_MINUTES, minutes).apply();
    }

    static boolean debugPermanent(Context context) {
        return get(context).getBoolean(DEBUG_PERMANENT, false);
    }

    static void setDebugPermanent(Context context, boolean permanent) {
        get(context).edit().putBoolean(DEBUG_PERMANENT, permanent).apply();
    }

    static boolean notificationsAsked(Context context) {
        return get(context).getBoolean(NOTIFICATIONS_ASKED, false);
    }

    static void setNotificationsAsked(Context context) {
        get(context).edit().putBoolean(NOTIFICATIONS_ASKED, true).apply();
    }
}
