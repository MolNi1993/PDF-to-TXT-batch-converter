package app.pdftotxt;

/**
 * Decides whether the debug log is written right now.
 * <ul>
 *     <li>manually switched on (until the app is closed) or "always on": active;</li>
 *     <li>first 24 hours after the first installation: active;</li>
 *     <li>otherwise only during the configured minutes after each app start (default 1).</li>
 * </ul>
 */
public final class DebugPolicy {
    private DebugPolicy() { }

    public static final long FIRST_INSTALL_WINDOW_MS = 24L * 60 * 60 * 1000;
    public static final int DEFAULT_MINUTES = 1;
    public static final int MAX_MINUTES = 100_000;

    public enum Reason { NONE, MANUAL, PERMANENT, FIRST_INSTALL, AFTER_START }

    public static Reason reason(long now, long firstInstallTime, long appStartTime,
                                int minutesAfterStart, boolean permanent, boolean manual) {
        if (manual) return Reason.MANUAL;
        if (permanent) return Reason.PERMANENT;
        if (firstInstallTime > 0 && now >= firstInstallTime && now < firstInstallTime + FIRST_INSTALL_WINDOW_MS) {
            return Reason.FIRST_INSTALL;
        }
        if (now >= appStartTime && now < afterStartEnd(appStartTime, minutesAfterStart)) return Reason.AFTER_START;
        return Reason.NONE;
    }

    public static long afterStartEnd(long appStartTime, int minutesAfterStart) {
        return appStartTime + Math.max(0, minutesAfterStart) * 60_000L;
    }

    /** Parses the minutes field of the settings; returns -1 for invalid input. */
    public static int parseMinutes(String text) {
        if (text == null) return -1;
        String trimmed = text.trim();
        if (trimmed.isEmpty() || trimmed.length() > 6) return -1;
        for (int i = 0; i < trimmed.length(); i++) {
            if (trimmed.charAt(i) < '0' || trimmed.charAt(i) > '9') return -1;
        }
        int value = Integer.parseInt(trimmed);
        return value > MAX_MINUTES ? -1 : value;
    }
}
