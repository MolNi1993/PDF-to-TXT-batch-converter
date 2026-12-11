package app.pdftotxt;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

/**
 * Language selection shown on the very first start (GitHub edition). Picking a language switches
 * the screen to it at once; "Continue" opens the app.
 */
public class LanguageActivity extends BaseActivity {
    private static final String TAG = "Language";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout content = column();
        content.setPadding(dp(24), dp(32), dp(24), dp(24));
        TextView title = label("PDF → TXT", 30, INK, true);
        content.addView(title);
        TextView heading = label(getString(R.string.choose_language), 22, ACCENT, true);
        heading.setPadding(0, dp(20), 0, dp(4));
        content.addView(heading);
        TextView hint = label(getString(R.string.choose_language_hint), 14, MUTED, false);
        hint.setPadding(0, 0, 0, dp(12));
        content.addView(hint);

        LinearLayout card = card(content);
        RadioGroup group = new RadioGroup(this);
        String current = Prefs.language(this);
        for (int i = 0; i < Languages.TAGS.length; i++) {
            RadioButton option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(Languages.NATIVE_NAMES[i]);
            option.setTag(Languages.TAGS[i]);
            option.setTextSize(17);
            option.setTextColor(INK);
            option.setButtonTintList(ColorStateList.valueOf(ACCENT));
            option.setPadding(dp(8), dp(10), dp(8), dp(10));
            group.addView(option);
            if (Languages.TAGS[i].equals(current)) option.setChecked(true);
        }
        group.setOnCheckedChangeListener((g, checkedId) -> {
            View checked = g.findViewById(checkedId);
            if (checked == null) return;
            String tag = (String) checked.getTag();
            if (tag.equals(Prefs.language(this))) return;
            Prefs.setLanguage(this, tag);
            recreate();
        });
        card.addView(group);

        primaryButton(getString(R.string.continue_button), content, () -> {
            Prefs.setLanguageChosen(this);
            DebugLog.i(TAG, "Language chosen on first start: " + Prefs.language(this));
            startActivity(new Intent(this, MainActivity.class));
            finish();
        });
        screen(content, null);
    }
}
