package me.hyunseob.droidpod;

/**
 * Which condition, if any, is worth a heads-up notification: one that can
 * cut DroidPod off while the app is not open on screen. The most pressing
 * one wins. Nothing here touches Android; the service posts the result.
 */
final class Alerts {
    private Alerts() {
    }

    static final class Alert {
        /** Names the condition and its detail: the same key means the same alert is already showing. */
        final String key;
        final String title;
        final String body;

        private Alert(String key, String title, String body) {
            this.key = key;
            this.title = title;
            this.body = body;
        }
    }

    /**
     * @param setupDone whether the user has finished setup once
     * @param batteryOk whether DroidPod is exempt from battery optimization
     * @param nowSeconds the wall clock, in seconds since the epoch
     * @return the alert to show, or null when nothing needs one
     */
    static Alert pick(BridgeState st, boolean setupDone, boolean batteryOk, long nowSeconds) {
        if (st.tsKeyExpired) {
            return new Alert("key_expired", Lang.t("Tailscale 密钥已过期"),
                    Lang.t("请重新登录，并在 Tailscale 管理后台关闭密钥过期。"));
        }
        if (setupDone && !st.funnelReady && !st.authUrl.isEmpty()) {
            return new Alert("needs_login:" + st.authUrl, Lang.t("需要登录 Tailscale"),
                    Lang.t("打开 DroidPod，把这台手机重新连回你的 tailnet。"));
        }
        if (setupDone && !batteryOk) {
            return new Alert("battery_opt", Lang.t("电池优化还开着"),
                    Lang.t("把 DroidPod 的电池用量设为「不限制」，免得被系统停掉。"));
        }
        if (st.tsKeyExpiringSoon && st.tsKeyExpiryAt > 0L) {
            int days = daysUntilKeyExpiry(st.tsKeyExpiryAt, nowSeconds);
            return new Alert("key_expiring:" + days, Lang.t("Tailscale 密钥快过期了"),
                    (days <= 1 ? Lang.t("24 小时内过期。") : Lang.t("还有 ") + days + Lang.t(" 天过期。"))
                            + Lang.t("请在 Tailscale 管理后台关闭密钥过期。"));
        }
        if (!st.recentBackgroundKillNotice.isEmpty()) {
            return new Alert("bg_kill:" + st.recentBackgroundKillNotice, Lang.t("DroidPod 被系统停掉了"),
                    st.recentBackgroundKillNotice);
        }
        return null;
    }

    /**
     * Whole days remaining before the Tailscale node key expires, or -1 if expiry is disabled.
     *
     * @param expiryAt when the key expires, in seconds since the epoch; 0 or less when it does not
     */
    static int daysUntilKeyExpiry(long expiryAt, long nowSeconds) {
        if (expiryAt <= 0L) return -1;
        long remainSec = expiryAt - nowSeconds;
        if (remainSec <= 0L) return 0;
        return (int) Math.max(1L, (remainSec + 86399L) / 86400L);
    }
}
