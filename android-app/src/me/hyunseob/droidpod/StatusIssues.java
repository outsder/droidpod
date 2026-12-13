package me.hyunseob.droidpod;

import java.util.ArrayList;
import java.util.List;

/**
 * What phone_status lists under issues: each permission or setup check that
 * needs the user, with what they have to do about it. Nothing here touches
 * Android; the service asks Android for the four flags.
 */
final class StatusIssues {
    private StatusIssues() {
    }

    static final class Issue {
        final String code;
        final String userAction;

        private Issue(String code, String userAction) {
            this.code = code;
            this.userAction = userAction;
        }
    }

    /** @param nowSeconds the wall clock, in seconds since the epoch */
    static List<Issue> collect(
            BridgeState st,
            boolean accessibilityEnabled,
            boolean notifListenerEnabled,
            boolean batteryOptIgnored,
            boolean postNotifsGranted,
            long nowSeconds) {
        List<Issue> issues = new ArrayList<>();
        if (!accessibilityEnabled) {
            issues.add(new Issue("accessibility_disabled",
                    Lang.t("在「设置 > 无障碍」里启用 DroidPod（安卓 13 以上先到应用信息右上角菜单点「允许受限设置」）。")));
        }
        if (!notifListenerEnabled) {
            issues.add(new Issue("notification_listener_disabled",
                    Lang.t("在「设置 > 通知 > 通知访问」里给 DroidPod 开通知访问。")));
        }
        if (!batteryOptIgnored) {
            issues.add(new Issue("battery_optimization_active",
                    Lang.t("在「设置 > 应用 > DroidPod > 电池」里把电池用量设为「不限制」，免得后台被系统停掉。")));
        }
        if (st.tsKeyExpired) {
            issues.add(new Issue("tailscale_key_expired",
                    Lang.t("Tailscale 节点密钥已过期。打开 DroidPod 重新登录，并在 Tailscale 管理后台关闭密钥过期。")));
        } else if (st.tsKeyExpiringSoon && st.tsKeyExpiryAt > 0L) {
            int days = Alerts.daysUntilKeyExpiry(st.tsKeyExpiryAt, nowSeconds);
            issues.add(new Issue("tailscale_key_expiring_soon",
                    Lang.t("Tailscale 节点密钥还有 ") + days + Lang.t(" 天过期。请在 Tailscale 管理后台给这台设备关闭密钥过期。")));
        }
        if (!st.recentBackgroundKillNotice.isEmpty()) {
            issues.add(new Issue("background_kill_detected", st.recentBackgroundKillNotice));
        }
        if (!postNotifsGranted) {
            issues.add(new Issue("post_notifications_denied",
                    Lang.t("在「设置 > 应用 > DroidPod > 通知」里允许通知，这样前台服务状态能一直显示。")));
        }
        if (!st.setupError.isEmpty()) {
            issues.add(new Issue("tailscale_setup_incomplete",
                    Lang.t("在 DroidPod 应用里完成 Tailscale 设置：") + st.setupError));
        }
        return issues;
    }
}
