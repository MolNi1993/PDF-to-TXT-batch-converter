package app.pdftotxt;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;

/** Settings: interface language (list collapsed by default) and debug log. */
public class SettingsActivity extends BaseActivity {
    private static final String TAG = "Settings";
    private static final String KEY_LANGUAGES_OPEN = "languages_open";

    private TextView debugStatus;
    private EditText minutesField;
    private final Runnable statusTicker = new Runnable() {
        @Override
        public void run() {
            refreshDebugStatus();
            main.postDelayed(this, 5000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout content = column();
        header(content, getString(R.string.settings), true, null);
        View spacer = new View(this);
        content.addView(spacer, new LinearLayout.LayoutParams(1, dp(12)));

        buildLanguageCard(content, savedInstanceState != null && savedInstanceState.getBoolean(KEY_LANGUAGES_OPEN));
        buildDebugCard(content);

        LinearLayout aboutCard = card(content);
        section(aboutCard, getString(R.string.about));
        TextView about = label(getString(R.string.about_text, BuildConfig.VERSION_NAME), 14, INK, false);
        about.setPadding(0, dp(10), 0, 0);
        aboutCard.addView(about);

        screen(content, null);
    }

    private RadioGroup languageGroup;

    private void buildLanguageCard(LinearLayout content, boolean open) {
        LinearLayout card = card(content);
        section(card, getString(R.string.language));
        String current = Prefs.language(this);
        Button toggle = button("", card, null);
        languageGroup = new RadioGroup(this);
        languageGroup.setPadding(dp(4), dp(8), dp(4), 0);
        for (int i = 0; i < Languages.TAGS.length; i++) {
            RadioButton option = new RadioButton(this);
            option.setId(View.generateViewId());
            option.setText(Languages.NATIVE_NAMES[i]);
            option.setTag(Languages.TAGS[i]);
            option.setTextSize(16);
            option.setTextColor(INK);
            option.setButtonTintList(ColorStateList.valueOf(ACCENT));
            option.setPadding(dp(8), dp(10), dp(8), dp(10));
            languageGroup.addView(option);
            if (Languages.TAGS[i].equals(current)) option.setChecked(true);
        }
        languageGroup.setOnCheckedChangeListener((group, checkedId) -> {
            View checked = group.findViewById(checkedId);
            if (checked == null) return;
            String tag = (String) checked.getTag();
            if (tag.equals(Prefs.language(this))) return;
            DebugLog.i(TAG, "Interface language changed to " + tag);
            Prefs.setLanguage(this, tag);
            recreate();
        });
        card.addView(languageGroup);
        languageGroup.setVisibility(open ? View.VISIBLE : View.GONE);
        updateToggle(toggle, current, open);
        toggle.setOnClickListener(v -> {
            boolean show = languageGroup.getVisibility() != View.VISIBLE;
            languageGroup.setVisibility(show ? View.VISIBLE : View.GONE);
            updateToggle(toggle, current, show);
        });
    }

    private void updateToggle(Button toggle, String current, boolean open) {
        boolean rtl = getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
        String arrow = open ? "▾" : (rtl ? "◂" : "▸");
        toggle.setText(getString(R.string.language_current, Languages.nativeName(current)) + "  " + arrow);
    }

    private void buildDebugCard(LinearLayout content) {
        LinearLayout card = card(content);
        section(card, getString(R.string.debug_log));
        debugStatus = label("", 14, INK, false);
        debugStatus.setPadding(0, dp(10), 0, dp(6));
        card.addView(debugStatus);

        CheckBox instant = checkBox(card, getString(R.string.debug_instant), DebugLog.isManual());
        instant.setOnCheckedChangeListener((button, checked) -> {
            DebugLog.setManual(checked);
            refreshDebugStatus();
        });

        TextView minutesLabel = label(getString(R.string.debug_minutes), 15, INK, false);
        minutesLabel.setPadding(0, dp(12), 0, 0);
        card.addView(minutesLabel);
        minutesField = new EditText(this);
        minutesField.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutesField.setText(String.valueOf(Prefs.debugMinutes(this)));
        minutesField.setTextColor(INK);
        minutesField.setBackgroundTintList(ColorStateList.valueOf(ACCENT));
        minutesField.setSelectAllOnFocus(true);
        card.addView(minutesField, new LinearLayout.LayoutParams(dp(160), -2));
        minutesField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                int minutes = DebugPolicy.parseMinutes(s.toString());
                if (minutes < 0) {
                    minutesField.setError(getString(R.string.minutes_invalid));
                    return;
                }
                if (minutes != Prefs.debugMinutes(SettingsActivity.this)) {
                    Prefs.setDebugMinutes(SettingsActivity.this, minutes);
                    DebugLog.i(TAG, "Minutes after app start set to " + minutes);
                }
                refreshDebugStatus();
            }
        });

        boolean permanentOn = Prefs.debugPermanent(this);
        CheckBox permanent = checkBox(card, getString(R.string.debug_permanent), permanentOn);
        minutesField.setEnabled(!permanentOn);
        permanent.setOnCheckedChangeListener((button, checked) -> {
            Prefs.setDebugPermanent(this, checked);
            minutesField.setEnabled(!checked);
            DebugLog.i(TAG, "Permanent logging " + (checked ? "on" : "off"));
            refreshDebugStatus();
        });

        TextView info = label(getString(R.string.debug_info), 13, MUTED, false);
        info.setPadding(0, dp(10), 0, dp(4));
        card.addView(info);
        button(getString(R.string.debug_show_logs), card, () -> startActivity(new Intent(this, LogActivity.class)));
    }

    private CheckBox checkBox(LinearLayout parent, String text, boolean checked) {
        CheckBox box = new CheckBox(this);
        box.setText(text);
        box.setTextSize(15);
        box.setTextColor(INK);
        box.setChecked(checked);
        box.setButtonTintList(ColorStateList.valueOf(ACCENT));
        box.setPadding(dp(8), dp(8), 0, dp(8));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(4);
        parent.addView(box, params);
        return box;
    }

    private void refreshDebugStatus() {
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, Ui.locale(this));
        String reason;
        switch (DebugLog.reason()) {
            case MANUAL:
                reason = getString(R.string.debug_reason_manual);
                break;
            case PERMANENT:
                reason = getString(R.string.debug_reason_permanent);
                break;
            case FIRST_INSTALL:
                reason = getString(R.string.debug_reason_install, format.format(new Date(DebugLog.firstInstallWindowEnd())));
                break;
            case AFTER_START:
                reason = getString(R.string.debug_reason_start, format.format(new Date(DebugLog.afterStartWindowEnd())));
                break;
            default:
                reason = null;
        }
        debugStatus.setText(reason == null ? getString(R.string.debug_inactive)
                : getString(R.string.debug_active) + "\n" + reason);
        debugStatus.setTextColor(reason == null ? MUTED : ACCENT);
    }

    @Override
    protected void onResume() {
        super.onResume();
        main.post(statusTicker);
    }

    @Override
    protected void onPause() {
        main.removeCallbacks(statusTicker);
        super.onPause();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_LANGUAGES_OPEN, languageGroup != null && languageGroup.getVisibility() == View.VISIBLE);
    }
}
