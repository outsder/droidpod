package me.hyunseob.droidpod;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Interface language: Simplified Chinese or English.
 *
 * The Chinese string is the key. {@link #t} returns it unchanged in Chinese
 * mode and looks up the English text otherwise, so call sites stay readable
 * and an untranslated string falls back to Chinese instead of blank.
 *
 * Default follows the system language (Chinese system -> Chinese, anything
 * else -> English); the Settings tab can pin either language.
 */
final class Lang {
    private static volatile boolean chinese = systemChinese();
    private static final Map<String, String> EN = new HashMap<>();

    private Lang() {
    }

    static boolean systemChinese() {
        return Locale.getDefault().getLanguage().startsWith("zh");
    }

    /**
     * Applies the saved choice ("auto"/"zh"/"en", from Prefs.language).
     * Pure Java on purpose: this class is compiled by test.sh on a plain JVM,
     * so it must not import android.* or Prefs. Call before building views.
     */
    static void init(String pref) {
        if ("zh".equals(pref)) {
            chinese = true;
        } else if ("en".equals(pref)) {
            chinese = false;
        } else {
            chinese = systemChinese();
        }
    }

    static void setChinese(boolean value) {
        chinese = value;
    }

    static boolean isChinese() {
        return chinese;
    }

    /** "zh" or "en", for passing to tsfunnel as DROIDPOD_LANG. */
    static String code() {
        return chinese ? "zh" : "en";
    }

    static String t(String zh) {
        if (chinese || zh == null) return zh;
        String en = EN.get(zh);
        return en == null ? zh : en;
    }

    private static void put(String zh, String en) {
        EN.put(zh, en);
    }

    static {
        put("Tailscale 密钥已过期", "Tailscale key expired");
        put("请重新登录，并在 Tailscale 管理后台关闭密钥过期。", "Sign in again and disable key expiry in the Tailscale admin console.");
        put("需要登录 Tailscale", "Tailscale sign-in required");
        put("打开 DroidPod，把这台手机重新连回你的 tailnet。", "Open DroidPod to reconnect this phone to your tailnet.");
        put("电池优化还开着", "Battery optimization is on");
        put("把 DroidPod 的电池用量设为「不限制」，免得被系统停掉。", "Set DroidPod battery usage to Unrestricted so Android does not stop it.");
        put("Tailscale 密钥快过期了", "Tailscale key expires soon");
        put("24 小时内过期。", "Expires within 24 hours.");
        put("还有 ", "Expires in ");
        put(" 天过期。", " days.");
        put("请在 Tailscale 管理后台关闭密钥过期。", " Disable key expiry in the Tailscale admin console.");
        put("DroidPod 被系统停掉了", "DroidPod was stopped by Android");
        put("已暂停。恢复之前远程访问关闭。", "Paused. Remote access is off until you resume.");
        put("正在切换到仅 Tailnet…", "Switching to Tailnet Only…");
        put("正在切换到 Public Funnel…", "Switching to Public Funnel…");
        put("DroidPod 正在启动…", "DroidPod standalone starting...");
        put("内存不足，系统停掉了 DroidPod。请把电池用量保持为「不限制」。", "Android stopped DroidPod due to low memory. Keep battery usage Unrestricted.");
        put("系统之前在后台停掉了 DroidPod。检查电池和自启动设置。", "Android stopped DroidPod in the background earlier. Check battery and autostart settings.");
        put("DroidPod 提醒", "DroidPod Alerts");
        put("连接、电池限制和 Tailscale 密钥过期提醒", "Connectivity, battery restriction, and Tailscale key expiry warnings");
        put("主页", "Home");
        put("设置", "Settings");
        put("完成设置", "Finish setup");
        put("只需完成一次这些步骤，即可把这台手机变成独立的 MCP 服务器。", "Complete these steps once to turn this phone into a standalone MCP server.");
        put("允许通知", "Allow notifications");
        put("开启无障碍服务", "Enable Accessibility service");
        put("开启通知访问", "Enable Notification access");
        put("关闭电池优化", "Disable battery optimization");
        put("连接 Tailscale 与 Funnel", "Connect Tailscale & Funnel");
        put("想改用仅 tailnet 内的私有访问，而不是公开 Funnel？去设置里切换模式 →", "Want private tailnet-only access instead of Public Funnel? Switch mode in Settings →");
        put("暂停", "Pause");
        put("去修复", "Fix");
        put("配对码", "Pairing code");
        put("复制", "Copy");
        put("换一个", "New");
        put("已生成新配对码。现有客户端保持连接。", "New pairing code. Existing clients stay connected.");
        put("连接新客户端时，在浏览器同意页面输入此配对码。", "Enter this code on the browser consent page when connecting a new client.");
        put("解锁", "Unlock");
        put("分享", "Share");
        put("分享 MCP URL", "Share MCP URL");
        put("复制首条提示词", "Copy first prompt");
        put("复制连接提示词", "Copy setup prompt");
        put("访问与保护", "Access & Protection");
        put("全部撤销", "Revoke All");
        put("已连接客户端", "Connected clients");
        put("拦截银行、双重验证器、密码管理器和钱包类应用", "Blocks banking, 2FA authenticators, password managers, and wallets");
        put("敏感应用已受保护。", "Sensitive apps are protected.");
        put("敏感应用不再受保护。", "Sensitive apps are no longer protected.");
        put("保护敏感应用", "Protect sensitive apps");
        put("智能体操控时，显示发光的屏幕边框、状态标签，以及滑向", "Shows a glowing screen border, a status label, and a cursor that glides to ");
        put("每次点击和滑动的光标。输入会等光标最多 0.3 秒。", "each tap and swipe while an agent is in control. Inputs wait up to 0.3 s for the cursor.");
        put("操控指示已开启。", "Control indicator enabled.");
        put("操控指示已隐藏。", "Control indicator hidden.");
        put("操控指示", "Control indicator");
        put("网络", "Network");
        put("公开 Funnel", "Public Funnel");
        put("仅 Tailnet", "Tailnet Only");
        put("公开 Funnel：供 Claude、ChatGPT、Meta Muse 使用 · ", "Public Funnel: for Claude, ChatGPT, Meta Muse · ");
        put("仅 Tailnet：仅你的 Tailscale 设备可访问", "Tailnet Only: private to your Tailscale devices");
        put("Tailscale 主机名", "Tailscale hostname");
        put("保存并重启", "Save & Restart");
        put("通知 Webhook", "Notification webhook");
        put("把每条新通知以 JSON 形式推送到公开或 tailnet 内的地址。", "Pushes each new notification as JSON to a public or tailnet endpoint.");
        put("Webhook 地址", "Webhook URL");
        put("签名密钥（可选）", "Signing secret (optional)");
        put("用 HMAC-SHA256 为每次推送签名", "Signs each delivery with HMAC-SHA256");
        put("应用过滤（可选）", "Apps filter (optional)");
        put("留空则发送敏感应用保护允许的全部应用。", "Leave blank to send every app allowed by Sensitive App Guard.");
        put("保存", "Save");
        put("发送测试", "Send Test");
        put("系统检查", "System checks");
        put("通知", "Notifications");
        put("无障碍服务", "Accessibility service");
        put("通知访问", "Notification access");
        put("电池优化", "Battery optimization");
        put("Tailscale 与 Funnel", "Tailscale & Funnel");
        put(" · OAuth 2.0 (PKCE S256) · 独立 tsnet", " · OAuth 2.0 (PKCE S256) · Standalone tsnet");
        put("先允许受限设置（Android 13+）", "Allow restricted settings first (Android 13+)");
        put("Android 会拦截侧载应用的无障碍和通知访问权限。", "Android blocks Accessibility and Notification access for sideloaded apps. ");
        put("打开应用信息 → 右上角 ⋮ 菜单 → 允许受限设置。", "Open App info → top-right ⋮ menu → Allow restricted settings. ");
        put("如果没有该选项，先试着开启一次无障碍服务再返回。", "If missing, try switching Accessibility on once and return.");
        put("打开应用信息", "Open App Info");
        put("/5 已就绪", " of 5 ready");
        put("显示常驻状态通知，让服务器保持运行。", "Shows the persistent status notification that keeps the server alive.");
        put("让已连接的智能体读取屏幕并执行点击。请开启 DroidPod 无障碍服务。", "Lets connected agents read the screen and perform taps. Turn on DroidPod Accessibility.");
        put("打开无障碍设置", "Open Accessibility Settings");
        put("让智能体读取新通知并直接回复。请开启 DroidPod 通知访问。", "Lets agents read incoming notifications and send inline replies. Turn on DroidPod Notifications.");
        put("打开通知访问设置", "Open Notification Access");
        put("防止设备闲置时 Android 冻结服务器。", "Prevents Android from freezing the server while the device sits idle.");
        put("允许后台运行", "Allow Background Use");
        put("让服务器状态通知保持可见。", "Keeps the server status notification visible.");
        put("允许", "Allow");
        put("开启 DroidPod 无障碍服务，以读取和操作屏幕。", "Turn on DroidPod Accessibility to read and operate the screen.");
        put("打开设置", "Open Settings");
        put("开启 DroidPod 通知访问，以读取和回复通知。", "Turn on DroidPod Notifications to read and reply to notifications.");
        put("允许不受限制地在后台运行。", "Allow unrestricted background operation.");
        put("已暂停。远程访问已关闭。", "Paused. Remote access is off.");
        put("已恢复。已连接客户端可再次访问这台手机。", "Resumed. Connected clients can reach this phone again.");
        put("撤销中…", "Revoking…");
        put("撤销", "Revoke");
        put("撤销 ", "Revoke ");
        put("M月d日 HH:mm", "MMM d, HH:mm");
        put("已配对 ", "Paired ");
        put("该客户端将立即失去访问权限。", "This client loses access right away. ");
        put("如需重新连接，必须用配对码重新批准。", "To connect again, it has to be approved with the pairing code.");
        put("取消", "Cancel");
        put("已撤销 ", "Revoked ");
        put(" 此前已被撤销。", " was already revoked.");
        put("无法连接服务器。未撤销任何客户端，请稍后再试。", "Could not reach the server. Nothing was revoked; try again in a moment.");
        put("配对已解锁。请在同意页面重新输入配对码。", "Pairing unlocked. Enter the code again on the consent page.");
        put("无法连接服务器。配对仍处于锁定状态，请稍后再试。", "Could not reach the server. Pairing is still locked; try again in a moment.");
        put("撤销全部客户端？", "Revoke all clients?");
        put("所有已连接客户端将立即失去访问权限。", "Every connected client loses access right away. ");
        put("如需重新连接，客户端必须用配对码重新批准。", "To connect again, a client has to be approved with the pairing code.");
        put("已撤销 1 个客户端。", "Revoked 1 client.");
        put(" 个客户端。", " clients.");
        put("请使用字母、数字和连字符。", "Use letters, digits and hyphens.");
        put("正在以此主机名重启：", "Restarting as ");
        put("仅 Tailnet。正在重启，公开访问已关闭。", "Tailnet Only. Restarting; public access is off.");
        put("公开 Funnel。正在重启，MCP URL 恢复公开。", "Public Funnel. Restarting; the MCP URL is public again.");
        put("请输入完整的 http:// 或 https:// 地址。", "Enter a full http:// or https:// URL.");
        put("Webhook 已关闭。", "Webhook is off.");
        put("Webhook 已保存。", "Webhook saved.");
        put("请先添加 Webhook 地址。", "Add a webhook URL first.");
        put("智能体提示词", "Agent prompt");
        put(" 已复制", " copied");
        put("该链接不是 Tailscale 链接，已取消打开。", "That link is not a Tailscale link, so it was not opened.");
        put("无法在此设备上打开该页面。", "Could not open that screen on this device.");
        put("已忽略非 Tailscale 授权密钥的设置数据。", "Ignored setup data that is not a Tailscale auth key.");
        put("应用外部（adb 或这台手机上的其他应用）请求更改 DroidPod 的 Tailscale 设置：\n", "Something outside the app (adb, or another app on this phone) asked to change DroidPod's Tailscale settings:\n");
        put("\n• 主机名：", "\n• Hostname: ");
        put("\n• 一个 Tailscale 授权密钥。这台手机将加入该密钥所属的 tailnet。", "\n• A Tailscale auth key. This phone will join the tailnet the key belongs to.");
        put("\n\n仅当这是你自己发起的操作时才应用。服务器将重启。", "\n\nApply only if you started this yourself. The server restarts.");
        put("应用 Tailscale 设置？", "Apply Tailscale settings?");
        put("忽略", "Ignore");
        put("应用", "Apply");
        put("Tailscale（仅 Tailnet）", "Tailscale (Tailnet only)");
        put("登录以将此设备加入你的 Tailscale tailnet。", "Sign in to add this device to your Tailscale tailnet.");
        put("打开 Tailscale 登录", "Open Tailscale Login");
        put("在 Tailscale 管理控制台开启 MagicDNS 和 HTTPS 证书。", "Enable MagicDNS and HTTPS certificates in the Tailscale admin console.");
        put("打开 DNS 设置", "Open DNS Settings");
        put("HTTPS 证书未开启。请在 Tailscale 管理控制台开启 HTTPS 和 Funnel。", "HTTPS certificates are off. Enable HTTPS and Funnel in the Tailscale admin console.");
        put("此节点尚未开启 Funnel。请在 Tailscale 管理控制台允许。", "Funnel is not enabled for this node yet. Allow it in the Tailscale admin console.");
        put("打开 Funnel 设置", "Open Funnel Settings");
        put("Tailscale 已连接", "Tailscale connected");
        put("正在通过 Let's Encrypt 签发 HTTPS 证书", "Issuing HTTPS certificate via Let's Encrypt");
        put("正在启动仅 Tailnet 的 HTTPS 监听…", "Starting Tailnet-only HTTPS listener…");
        put("正在开启 Tailscale Funnel…", "Opening Tailscale Funnel…");
        put("正在连接 Tailscale…", "Connecting to Tailscale…");
        put("已暂停", "Paused");
        put("恢复前，远程访问和 Webhook 均关闭。", "Remote access and webhooks are off until you resume.");
        put("恢复", "Resume");
        put("重新连接中…", "Reconnecting…");
        put("Tailscale 连接中断，正在自动重连。", "Tailscale connection interrupted. Reconnecting automatically.");
        put("运行中 · ", "Live · ");
        put("正在检查客户端…", "Checking clients…");
        put("尚无客户端配对", "No clients paired yet");
        put(" 个客户端", " client");
        put(" · TLS 已启用", " · TLS active");
        put("请重新登录，并在 Tailscale 管理控制台关闭密钥过期。", "Sign in again and disable key expiry in the Tailscale admin console.");
        put("登录以将此设备连接到你的 tailnet。", "Sign in to connect this device to your tailnet.");
        put("登录", "Sign In");
        put("需要设置 HTTPS", "HTTPS setup required");
        put("需要设置 Funnel", "Funnel setup required");
        put("去设置", "Configure");
        put("正在签发 HTTPS 证书…", "Issuing HTTPS certificate…");
        put("Tailscale 已连接 · ", "Tailscale connected · ");
        put("正在启动监听…", "Starting listener…");
        put("无障碍服务已关闭。", "Accessibility service is off.");
        put("通知访问已关闭。", "Notification access is off.");
        put("通知已禁用。", "Notifications are disabled.");
        put("电池优化正在限制后台运行。", "Battery optimization is restricting background use.");
        put("Tailscale 密钥将在 24 小时内过期。", "Tailscale key expires within 24 hours.");
        put("Tailscale 密钥将在 ", "Tailscale key expires in ");
        put(" 天后过期。", " days.");
        put("请在管理控制台关闭密钥过期。", " Disable key expiry in the admin console.");
        put("控制台", "Console");
        put("不到 1 分钟", "less than a minute");
        put("1 分钟", "1 minute");
        put(" 分钟", " minutes");
        put("因配对码多次输错，配对已锁定 ", "Pairing is locked for ");
        put("。如果不是你操作的，说明有人在猜测配对码。", " after wrong codes. If that was not you, someone else is guessing.");
        put("Tailscale 连接后显示", "Appears once Tailscale is connected");
        put("设备   ", "Device   ");
        put("请帮我通过 DroidPod 连接我的安卓手机，地址是 ", "Help me connect my Android phone via DroidPod at ");
        put("，使用 Streamable HTTP 和 OAuth。", " using Streamable HTTP and OAuth. ");
        put("MCP 客户端必须在我的 tailnet 内。", "The MCP client must be on my tailnet. ");
        put("如果你直接处理 OAuth，在服务端公布时请使用 RFC 8628 Device Flow。用 urn:ietf:params:oauth:grant-type:device_code 注册，并请求 phone:read，不要用 localhost 回调。", "If you handle OAuth directly, use RFC 8628 Device Flow when advertised. Register for urn:ietf:params:oauth:grant-type:device_code and request phone:read without a localhost callback. ");
        put("把请求码和验证链接给我看，令牌保密，并轮询等待批准。", "Show me the request code and verification link, keep tokens private and poll for approval. ");
        put("如果无法添加远程 MCP 服务器，请指导我通过连接器设置添加。", "If you cannot add a remote MCP server, guide me through connector settings. ");
        put("我只会在 DroidPod 同意页面输入配对码。", "I will enter the pairing code only on the DroidPod consent page. ");
        put("授权后调用 phone_status，并报告任何设置问题。", "Once authorized, call phone_status and report any setup issues.");
        put("调用 phone_status 检查我的安卓手机。根据我的目标，建议", "Call phone_status to check my Android phone. Based on my goals, suggest ");
        put("三件你能用它做的有用任务。可以提议一个计算器演示。等我选择后再动手。", "three useful tasks you can do with it. Offer a Calculator demo. Wait for me to choose.");
        put("把首条提示词粘贴到已配对的智能体，检查连接并获取使用灵感。", "Paste the first prompt into a paired agent to check the connection and get ideas.");
        put("请使用 tailnet 内的客户端。云端智能体需要在设置中改用公开 Funnel。", "Use a client on your tailnet. Cloud agents need Public Funnel in Settings.");
        put("把连接提示词粘贴到 Muse、Grok Bot 或其他智能体。如有需要，在连接器设置中添加 MCP URL。", "Paste the setup prompt into Muse, Grok Bot or another agent. If needed, add the MCP URL in connector settings.");
        put("检查中…", "Checking…");
        put("尚无配对", "None paired yet");
        put(" 个已连接", " connected");
        put("5/5 已就绪", "5/5 ready");
        put(" · 隐藏", " · Hide");
        put(" · 展开", " · Show");
        put("关闭", "Off");
        put("开启", "On");
        put("正在发送测试…", "Sending test…");
        put("已关闭。添加地址后，新通知到达即推送。", "Off. Add a URL to push new notifications as they arrive.");
        put("已暂停。恢复前不会推送通知。", "Paused. Notifications are not pushed until you resume.");
        put("运行中。尚未发送通知。", "Active. No notifications sent yet.");
        put("已暂停 · ", "Paused · ");
        put("（仍在处理 · ", " (still working · ");
        put(" 秒）", "s)");
        put("（通常 20–45 秒 · ", " (usually 20–45s · ");
        put("（通常 20–45 秒）…", " (usually 20–45s)…");
        put("在「设置 > 无障碍」里启用 DroidPod（安卓 13 以上先到应用信息右上角菜单点「允许受限设置」）。", "Enable DroidPod under Settings > Accessibility (on Android 13+, first open App info > menu > Allow restricted settings).");
        put("在「设置 > 通知 > 通知访问」里给 DroidPod 开通知访问。", "Enable Notification access for DroidPod under Settings > Notifications > Notification access.");
        put("在「设置 > 应用 > DroidPod > 电池」里把电池用量设为「不限制」，免得后台被系统停掉。", "Set DroidPod battery usage to Unrestricted under Settings > Apps > DroidPod > Battery so Android does not stop it in the background.");
        put("Tailscale 节点密钥已过期。打开 DroidPod 重新登录，并在 Tailscale 管理后台关闭密钥过期。", "The Tailscale node key expired. Open DroidPod to sign in again and disable key expiry in the Tailscale admin console.");
        put("Tailscale 节点密钥还有 ", "Tailscale node key expires in ");
        put(" 天过期。请在 Tailscale 管理后台给这台设备关闭密钥过期。", " day(s). Disable key expiry for this device in the Tailscale admin console.");
        put("在「设置 > 应用 > DroidPod > 通知」里允许通知，这样前台服务状态能一直显示。", "Allow notifications for DroidPod under Settings > Apps > DroidPod > Notifications so the foreground service status stays visible.");
        put("在 DroidPod 应用里完成 Tailscale 设置：", "Finish Tailscale setup in the DroidPod app: ");
        put("这个 tailnet 还没开启 Funnel。", "Funnel is not enabled for this tailnet yet.");
        put("这个 tailnet 还没开启 MagicDNS 和 HTTPS 证书。", "MagicDNS and HTTPS certificates are not enabled for this tailnet yet.");
        put("已加入 tailnet，正在启动仅 Tailnet 监听…", "Joined the tailnet. Starting the Tailnet-only listener…");
        put("已加入 tailnet，正在打开 Funnel…", "Joined the tailnet. Opening Funnel…");
        put("正在获取 Let's Encrypt 证书…第一次可能要一分钟。", "Getting a Let's Encrypt certificate… The first time can take a minute.");
        put("证书申请失败，正在重试：", "Certificate request failed, retrying: ");
        put("正在通过 Tailscale Funnel 提供 MCP 服务。", "Serving MCP over Tailscale Funnel.");
        put("正在仅通过你的 Tailnet 提供 MCP 服务。", "Serving MCP on your Tailnet only.");
        put("需要登录 Tailscale。打开 DroidPod 重新连接。", "Tailscale sign-in required. Open DroidPod to reconnect.");
        put("Tailscale 密钥已过期。重新登录以恢复连接。", "Tailscale key expired. Sign in again to reconnect.");
        put("需要登录 Tailscale。", "Tailscale sign-in required.");
        put("Tailscale 连接中断，正在重连…", "Tailscale connection interrupted. Reconnecting…");
        put("登录 Tailscale，让这台手机上线。", "Sign in to Tailscale to bring this phone online.");
        put("找不到 libtsfunnel.so：", "Missing libtsfunnel.so at ");
        put("正在以 \"", "Starting Tailscale as \"");
        put("\" 启动 Tailscale…", "\"…");
        put("Tailscale 进程已停止（", "Tailscale process stopped (");
        put("），正在重启…", "). Restarting…");
        put("错误：", "Error: ");
        put("上次测试失败：服务正在启动，稍后再试。", "Last test failed: the server is starting. Try again in a moment.");
        put("上次", "Last ");
        put("失败：", " failed: ");
        put("无响应", "no answer");
        put("语言", "Language");
        put("跟随系统", "Follow system");
        put("简体中文", "简体中文");
        put("界面语言，默认跟随系统", "Interface language; follows the system by default");
        put("连接已中断", "Connection lost");
        put("DroidPod 已离线超过 5 分钟。检查手机网络，或打开 DroidPod 查看。", "DroidPod has been offline for over 5 minutes. Check the phone network or open DroidPod.");
        put("连接已恢复", "Connection restored");
        put("DroidPod 已重新上线。", "DroidPod is back online.");
        put("无障碍服务被停掉了", "Accessibility service was stopped");
        put("系统可能在后台停掉了 DroidPod。重新开启无障碍服务，并检查电池和自启动设置。", "Android may have stopped DroidPod in the background. Re-enable Accessibility and check battery and autostart settings.");
        put("通知访问被停掉了", "Notification access was stopped");
        put("重新给 DroidPod 开通知访问，并检查电池和自启动设置。", "Re-enable Notification access for DroidPod and check battery and autostart settings.");
        put("定时任务", "Scheduled tasks");
        put("每天到点自动打开指定应用，适合签到类场景。手机需解锁、联网。", "Opens an app automatically every day, e.g. for daily sign-in. The phone must be unlocked and online.");
        put("应用名或包名", "App name or package");
        put("时间，如 09:00", "Time, e.g. 09:00");
        put("添加定时任务", "Add scheduled task");
        put("清空定时任务", "Clear scheduled tasks");
        put("暂无定时任务", "No scheduled tasks");
        put("每天 ", "Daily ");
        put(" 打开 ", " open ");
        put("定时任务已添加", "Scheduled task added");
        put("定时任务已清空", "Scheduled tasks cleared");
        put("格式不对：填应用名和 09:00 这样的时间", "Invalid format: enter an app and a time like 09:00");
        put("定时任务已执行", "Scheduled task ran");
        put("定时任务执行失败", "Scheduled task failed");
        put("已打开 ", "Opened ");
        put("DroidPod 已暂停，定时任务跳过。", "DroidPod is paused; the scheduled task was skipped.");
    }
}
