package app.pdftotxt;

import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** Applies the interface language chosen in the settings to activities and the service. */
final class Lang {
    private Lang() { }

    static Locale locale(String tag) {
        if ("zh".equals(tag)) return Locale.SIMPLIFIED_CHINESE;
        return new Locale(tag);
    }

    static Context wrap(Context base) {
        Locale locale = locale(Prefs.language(base));
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        return base.createConfigurationContext(config);
    }
}
