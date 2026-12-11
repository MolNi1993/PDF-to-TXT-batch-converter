package app.pdftotxt;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Common look and behaviour: chosen interface language, edge-to-edge layout, simple building blocks. */
abstract class BaseActivity extends Activity {
    static final int INK = Color.rgb(27, 41, 58);
    static final int MUTED = Color.rgb(88, 106, 120);
    static final int ACCENT = Color.rgb(18, 112, 110);
    static final int BG = Color.rgb(245, 248, 249);
    static final int LINE = Color.rgb(220, 228, 231);
    static final int DISABLED = Color.rgb(176, 190, 197);

    protected final Handler main = new Handler(Looper.getMainLooper());
    private String appliedLanguage;

    @Override
    protected void attachBaseContext(Context base) {
        appliedLanguage = Prefs.language(base);
        super.attachBaseContext(Lang.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupWindow();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.language(this).equals(appliedLanguage)) recreate();
    }

    @SuppressWarnings("deprecation")
    private void setupWindow() {
        Window window = getWindow();
        window.getDecorView(); // creates the window's views; the insets controller needs them
        window.setStatusBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false);
            window.setNavigationBarColor(Color.TRANSPARENT);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(light, light);
            }
        } else {
            int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) {
                flags |= View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                window.setNavigationBarColor(Color.TRANSPARENT);
            } else {
                window.setNavigationBarColor(INK);
            }
            window.getDecorView().setSystemUiVisibility(flags);
        }
    }

    /** Root layout: scrollable content plus an optional fixed bar at the bottom; keeps clear of system bars and keyboard. */
    protected LinearLayout screen(LinearLayout content, View bottomBar) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        if (bottomBar != null) root.addView(bottomBar, new LinearLayout.LayoutParams(-1, -2));
        applyInsets(root);
        setContentView(root);
        return root;
    }

    @SuppressWarnings("deprecation")
    private void applyInsets(View root) {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            view.setPadding(left, top, right, bottom);
            return Build.VERSION.SDK_INT >= 30 ? WindowInsets.CONSUMED : insets.consumeSystemWindowInsets();
        });
        root.requestApplyInsets();
    }

    protected LinearLayout column() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(16), dp(20), dp(24));
        return content;
    }

    /** Header row with optional back button, title and optional view at the end (e.g. menu). */
    protected TextView header(LinearLayout parent, String title, boolean back, View end) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        if (back) {
            ImageButton backButton = iconButton(R.drawable.ic_back, getString(R.string.back), this::finish);
            row.addView(backButton, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
        TextView titleView = label(title, back ? 24 : 30, INK, true);
        row.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1));
        if (end != null) row.addView(end, new LinearLayout.LayoutParams(dp(48), dp(48)));
        parent.addView(row);
        return titleView;
    }

    protected ImageButton iconButton(int drawable, String description, Runnable action) {
        ImageButton button = new ImageButton(this);
        button.setImageResource(drawable);
        button.setContentDescription(description);
        button.setColorFilter(INK);
        TypedValue value = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, value, true);
        button.setBackgroundResource(value.resourceId);
        if (action != null) button.setOnClickListener(v -> action.run());
        return button;
    }

    protected LinearLayout card(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(16));
        card.setBackground(background);
        card.setElevation(dp(2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(16);
        parent.addView(card, params);
        return card;
    }

    protected TextView label(CharSequence text, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(color);
        view.setTextSize(sizeSp);
        view.setGravity(Gravity.START);
        view.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    protected TextView section(LinearLayout parent, String text) {
        TextView view = label(text, 14, ACCENT, true);
        parent.addView(view);
        return view;
    }

    protected Button button(CharSequence text, LinearLayout parent, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextColor(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{DISABLED, ACCENT}));
        button.setAllCaps(false);
        if (action != null) button.setOnClickListener(v -> action.run());
        if (parent != null) {
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
            params.topMargin = dp(5);
            parent.addView(button, params);
        }
        return button;
    }

    /** Filled button for the main action. */
    protected Button primaryButton(CharSequence text, LinearLayout parent, Runnable action) {
        Button button = button(text, parent, action);
        button.setTextColor(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{Color.WHITE, Color.WHITE}));
        button.setBackgroundTintList(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{DISABLED, ACCENT}));
        return button;
    }

    protected int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
