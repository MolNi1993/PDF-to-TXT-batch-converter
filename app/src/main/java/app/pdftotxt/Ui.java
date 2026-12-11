package app.pdftotxt;

import android.content.Context;

import java.util.Locale;

/** Small formatting helpers shared by screens and the notification. */
final class Ui {
    private Ui() { }

    static Locale locale(Context context) {
        return context.getResources().getConfiguration().getLocales().get(0);
    }

    static String percent(Context context, int percent) {
        return String.format(locale(context), "%d %%", percent);
    }
}
