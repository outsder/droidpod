package me.hyunseob.droidpod;

/** What the main screen shows for a given state, worked out without a view. */
final class MainUiTest {
    private static final long NOW = 1_765_500_000L;

    static void run() {
        Lang.setChinese(true);
        banner();
        tailscaleStep();
        setup();
        cards();
        connectionNames();
        BridgeState.update(bs -> reset(bs));
    }

    private static void reset(BridgeState.Editor bs) {
        bs.funnelReady = false;
        bs.mcpUrl = "";
        bs.authUrl = "";
        bs.lastStatus = "Starting…";
        bs.setupError = "";
        bs.funnelHelpUrl = "";
        bs.certProvisioning = false;
        bs.certProvisioningSince = 0L;
        bs.tsOnline = true;
        bs.tsKeyExpired = false;
        bs.tsKeyExpiryAt = 0L;
        bs.tsKeyExpiringSoon = false;
        bs.recentBackgroundKillNotice = "";
        bs.clientCount = -1;
        bs.clientNames = "";
        bs.pairingLockedUntilElapsed = 0L;
        bs.webhookLast = "";
        bs.webhookLastOk = true;
    }

    /** A phone with every permission granted, in the state setup prepares. */
    private static MainUi.Inputs inputs(BridgeState.Edit setup) {
        MainUi.Inputs in = new MainUi.Inputs();
        in.st = BridgeState.update(bs -> {
            reset(bs);
            setup.apply(bs);
        });
        in.notifOk = true;
        in.accessOk = true;
        in.listenerOk = true;
        in.batteryOk = true;
        in.setupCompletedOnce = true;
        in.activeTab = MainUi.TAB_HOME;
        in.manualSetupStep = -1;
        in.sdk = 36;
        in.elapsedNow = 100_000L;
        in.nowSeconds = NOW;
        in.pairingCode = "123456";
        return in;
    }

    private static void connectionNames() {
        MainUi.Inputs in = inputs(bs -> {
            bs.funnelReady = true;
            bs.mcpUrl = "https://droidpod-1.green-fox.ts.net/mcp";
        });
        Check.eq("设备   droidpod-1\nTailnet  green-fox", MainUi.of(in).connectionNames,
                "show the issued name including any collision suffix");
        in.paused = true;
        Check.eq(null, MainUi.of(in).connectionNames, "hide setup names while paused");
        for (String url : new String[]{"", "https://p.ts.net/mcp", "https://p.t.ts.net:444/mcp",
                "https://p.t.ts.net/mcp?x", "https://p.t.ts.net.example.org/mcp"}) {
            MainUi ui = MainUi.of(inputs(bs -> { bs.funnelReady = true; bs.mcpUrl = url; }));
            Check.eq(null, ui.connectionNames, "do not shorten unsupported addresses");
            if (!url.isEmpty()) Check.eq(url, ui.urlText, "keep the full address");
        }
    }

    private static void banner() {
        MainUi.Inputs in = inputs(bs -> {
            bs.funnelReady = true;
            bs.clientCount = 2;
        });
        MainUi ui = MainUi.of(in);
        Check.eq("运行中 · 公开 Funnel", ui.statusTitle, "a live server says so");
        Check.eq("2 个客户端 · TLS 已启用", ui.statusDetail, "with the clients counted");
        Check.eq(MainUi.Tone.GREEN, ui.bannerTone, "in green");
        Check.eq("暂停", ui.statusAction, "and offers to pause");
        Check.that(!ui.statusPrimary && ui.statusRun.act == MainUi.Act.TOGGLE_PAUSE, "as a quiet button");

        in.paused = true;
        ui = MainUi.of(in);
        Check.eq("已暂停", ui.statusTitle, "a paused server says so even while live");
        Check.that(ui.statusPrimary && "恢复".equals(ui.statusAction), "and puts Resume forward");

        in = inputs(bs -> {
            bs.funnelReady = true;
            bs.tsOnline = false;
        });
        ui = MainUi.of(in);
        Check.eq("重新连接中…", ui.statusTitle, "an outage while live reads as reconnecting");
        Check.that(ui.spinning && ui.bannerTone == MainUi.Tone.AMBER, "with a spinner on amber");

        in = inputs(bs -> {
            bs.authUrl = "https://login.tailscale.com/a/1";
            bs.tsKeyExpired = true;
        });
        in.paused = true;
        ui = MainUi.of(in);
        Check.eq("Tailscale 密钥已过期", ui.statusTitle, "a needed sign-in wins over the pause");
        Check.eq(MainUi.Act.OPEN_TAILSCALE, ui.statusRun.act, "and its button opens the sign-in link");
        Check.eq("https://login.tailscale.com/a/1", ui.statusRun.url, "as tsfunnel gave it");

        in = inputs(bs -> {
            bs.certProvisioning = true;
            bs.certProvisioningSince = 30_000L;
        });
        ui = MainUi.of(in);
        Check.eq("Tailscale 已连接 · Let's Encrypt（仍在处理 · 70 秒）", ui.statusDetail,
                "a slow certificate shows how long it has taken");
        Check.eq("Let's Encrypt（通常 20–45 秒）…", MainUi.certWait("Let's Encrypt", 0L, 5000L),
                "one that has not started counting shows the usual time");
        Check.eq("Let's Encrypt（通常 20–45 秒 · 12 秒）", MainUi.certWait("Let's Encrypt", 1000L, 13_500L),
                "one under a minute shows both");
    }

    private static void tailscaleStep() {
        MainUi ui = MainUi.of(inputs(bs -> bs.setupError = "Funnel is off"));
        Check.eq(MainUi.TODO, ui.tsState, "a setup error leaves the Tailscale step to do");
        Check.eq("打开 Funnel 设置", ui.tsAction, "pointing at the Funnel settings");
        Check.eq(MainUi.DNS_SETTINGS_URL, ui.tsRun.url, "at the DNS page when control gave no link");
        Check.eq("需要设置 Funnel", ui.statusTitle, "and the banner names Funnel");

        MainUi.Inputs in = inputs(bs -> {
            bs.setupError = "HTTPS is off";
            bs.funnelHelpUrl = "https://login.tailscale.com/f/1";
        });
        ui = MainUi.of(in);
        Check.eq("https://login.tailscale.com/f/1", ui.tsRun.url, "control's own link is used when there is one");
        Check.that(ui.tsDesc.startsWith("HTTPS 证书未开启。"), "an HTTPS error is explained as one");

        in.tailnetOnly = true;
        ui = MainUi.of(in);
        Check.eq("Tailscale（仅 Tailnet）", ui.tsTitle, "Tailnet Only mode names the step for it");
        Check.eq(MainUi.Act.OPEN_WEB, ui.tsRun.act, "and opens the DNS settings");
        Check.eq("需要设置 HTTPS", ui.statusTitle, "under a banner that names HTTPS");

        ui = MainUi.of(inputs(bs -> bs.mcpUrl = "https://p.ts.net/mcp"));
        Check.eq(MainUi.WAITING, ui.tsState, "with a link but no listener the step waits");
        Check.eq("正在开启 Tailscale Funnel…", ui.tsSubProgress, "on Funnel");
        Check.eq("Tailscale 已连接", ui.tsSubDone, "after the connection");
    }

    private static void setup() {
        MainUi.Inputs in = inputs(bs -> { });
        in.setupCompletedOnce = false;
        in.accessOk = false;
        in.listenerOk = false;
        MainUi ui = MainUi.of(in);
        Check.that(ui.showFirstRunSetup && !ui.markSetupCompleted, "an unfinished first run shows the setup");
        Check.eq(1, ui.activeSetupIdx, "opened at the first step still to do");
        Check.that(ui.needRestricted, "with the restricted-settings help on Android 13 and later");
        Check.eq("无障碍服务已关闭。", ui.warningText, "and the warning names the first missing permission");
        Check.eq(MainUi.Act.SHOW_CHECKS, ui.warningRun.act, "with a way to the checks");

        in.manualSetupStep = 2;
        Check.eq(2, MainUi.of(in).activeSetupIdx, "a step unfolded by hand stays open while it is to do");
        in.manualSetupStep = 0;
        Check.eq(1, MainUi.of(in).activeSetupIdx, "but not once it is done");
        in.sdk = 32;
        Check.that(!MainUi.of(in).needRestricted, "before Android 13 there is no restricted-settings help");

        in = inputs(bs -> bs.funnelReady = true);
        in.setupCompletedOnce = false;
        in.manualSetupStep = 3;
        ui = MainUi.of(in);
        Check.that(ui.markSetupCompleted && !ui.showFirstRunSetup, "five of five completes the setup");
        Check.eq(-1, ui.manualSetupStep, "and folds the step that was open");
        Check.eq("5/5 已就绪 · 展开", ui.checksSummary, "with the checks folded away");

        in.batteryOk = false;
        ui = MainUi.of(in);
        Check.that(ui.markSetupCompleted && !ui.showFirstRunSetup, "a live server counts as set up even with a check missing");
        Check.eq(3, ui.manualSetupStep, "and leaves the open step alone");
        Check.eq("4/5 已就绪 · 隐藏", ui.checksSummary, "with the checks shown");
    }

    private static void cards() {
        MainUi.Inputs in = inputs(bs -> {
            bs.pairingLockedUntilElapsed = 100_000L + 61_000L;
            bs.tsKeyExpiringSoon = true;
            bs.tsKeyExpiryAt = NOW + 3 * 86400L;
            bs.clientCount = 1;
            bs.clientNames = "Claude";
            bs.webhookLast = "Delivered";
            bs.webhookLastOk = false;
        });
        in.webhookConfigured = true;
        MainUi ui = MainUi.of(in);
        Check.eq("123 456", ui.codeText, "the pairing code is shown in two halves");
        Check.eq("因配对码多次输错，配对已锁定 2 分钟。如果不是你操作的，说明有人在猜测配对码。",
                ui.pairingLockText, "a lock shows the minutes left, rounded up");
        Check.eq("Tailscale 密钥将在 3 天后过期。请在管理控制台关闭密钥过期。", ui.warningText,
                "a key about to expire warns with the days left");
        Check.eq(MainUi.MACHINES_SETTINGS_URL, ui.warningRun.url, "and links the machines page");
        Check.eq("1 个已连接 · Claude", ui.clientsText, "clients are counted and named");
        Check.that(ui.canRevoke && !ui.hasUrl, "they can be revoked; there is no address to copy yet");
        Check.eq("开启", ui.webhookBadge, "a configured webhook is on");
        Check.that("Delivered".equals(ui.webhookLine) && ui.webhookLineTone == MainUi.Tone.AMBER,
                "and a failed delivery shows in amber");

        in.paused = true;
        in.webhookTesting = true;
        ui = MainUi.of(in);
        Check.eq("已暂停", ui.webhookBadge, "a pause shows on the webhook badge");
        Check.that("正在发送测试…".equals(ui.webhookLine) && !ui.webhookTestEnabled, "a running test holds the button");

        in = inputs(bs -> bs.pairingLockedUntilElapsed = 100_000L + 30_000L);
        ui = MainUi.of(in);
        Check.that(ui.pairingLockText.startsWith("因配对码多次输错，配对已锁定 不到 1 分钟"), "a short lock says so");
        Check.eq("关闭", ui.webhookBadge, "no webhook is off");
        in.elapsedNow = 200_000L;
        Check.eq(null, MainUi.of(in).pairingLockText, "a lock that has run out is not shown");
    }
}
