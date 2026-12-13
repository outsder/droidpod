<p align="center">
  <img src="docs/assets/droidpod-icon.png" width="96" alt="DroidPod 应用图标">
</p>

<h1 align="center">DroidPod</h1>

<p align="center"><strong>给你的 AI 智能体一台真手机。</strong><br>一个 APK。不用电脑。不用 root。</p>

> **本仓库为中文汉化版**，原项目：[HyunSeob/droidpod](https://github.com/HyunSeob/droidpod)。界面与授权页已汉化为简体中文，并修复了部分客户端动态注册连接被拦的问题。

<p align="center">
  <a href="https://github.com/outsder/droidpod/actions/workflows/ci.yml"><img src="https://github.com/outsder/droidpod/actions/workflows/ci.yml/badge.svg" alt="CI"></a>
  <a href="https://github.com/outsder/droidpod/releases"><img src="https://img.shields.io/github/v/release/outsder/droidpod?sort=semver" alt="Release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="License: MIT"></a>
  <img src="https://img.shields.io/badge/Android-9%2B%20%C2%B7%20arm64-3DDC84" alt="Android 9+ arm64">
  <img src="https://img.shields.io/badge/MCP-Streamable%20HTTP%20%2B%20OAuth%202.0-8A2BE2" alt="MCP Streamable HTTP + OAuth 2.0">
</p>

把一台闲置安卓手机变成远程 MCP 服务器。你的智能体可以打开原生应用、读取屏幕、回复通知。

<p align="center">
  <a href="https://github.com/outsder/droidpod/releases/latest"><strong>安装与连接</strong></a> ·
  <a href="https://hyunseob.github.io/droidpod/?scene=apps#stage">查看三个演示</a> ·
  <a href="#文档">文档</a>
</p>

<p align="center">
  <a href="https://hyunseob.github.io/droidpod/?scene=apps#stage"><img src="docs/assets/booking-demo.gif" width="704" alt="模拟演示：智能体找到晚餐预订，并在 WhatsApp 家庭群里分享时间、地址和地图"></a><br>
  <em>模拟演示 · 智能体找到晚餐预订，并在 WhatsApp 家庭群里分享。</em>
</p>

## 能做什么？

配对后可以这样跟智能体说。例子取决于你手机上的应用和账号。

| 你对智能体说 | 安卓手机上发生什么 |
| --- | --- |
| “我不在的时候错过了什么？” | 智能体读取最近通知并总结。 |
| “回复 Mina 我晚到十分钟。” | 如果应用支持通知内快捷回复，就直接用它回复。 |
| “找到今晚的预订，把地址发到家庭群。” | 读取预订信息，切到聊天应用发送详情。 |
| “比较两张优惠券，下单前告诉我总价。” | 检查购物车，报告优惠后价格。 |
| “装了哪些日历应用？” | 搜索可启动应用列表，不用逐个打开。 |

事件驱动流程可以用[通知 Webhook](docs/webhook.md)，把所选应用的新提醒转发到你自己的接口。

## 为什么选 DroidPod？

DroidPod 把 MCP 服务器跑在手机本身上。手机连着 Wi-Fi 放着就行，电脑可以关机。

| | 桌面智能体用 USB ADB | DroidPod |
| --- | --- | --- |
| 手机连接跑在哪 | 连着的电脑上 | 安卓应用内部 |
| 手机上要设置什么 | 开 USB 调试并授权电脑 | 授予无障碍和通知访问权限 |
| 智能体怎么连接 | 通过电脑的 ADB 工具 | 通过 HTTPS，用 MCP 和 OAuth |
| 怎么停止访问 | 拔 USB 或撤销调试授权 | 点**暂停**或**全部撤销** |

## 快速开始

准备一台**闲置的 arm64 手机，安卓 9 或更高版本**，一个 [Tailscale 账号](https://tailscale.com)，以及支持 Streamable HTTP 远程 MCP + OAuth 的客户端。

> **早期版本。** 目前设备测试只覆盖一台运行安卓 17 的 POCO X3 Pro。配对前请先看[智能体能访问什么](#安全与隐私)。

<p align="center">
  <a href="https://github.com/outsder/droidpod/releases/latest"><img src="docs/assets/install-qr.png" width="164" alt="在安卓手机上扫码安装 DroidPod"></a><br>
  <strong>安卓扫码安装</strong> · <a href="https://github.com/outsder/droidpod/releases/latest">GitHub Releases</a>
</p>

1. **安装 APK。** 扫二维码，或在手机上打开[安装与连接](https://github.com/outsder/droidpod/releases/latest)。也可以[下载 APK 和校验和](https://github.com/outsder/droidpod/releases/latest)。
2. **完成应用内检查。** 允许通知、无障碍和通知访问，再把 DroidPod 排除在电池优化之外。安卓 13+ 可能要先点**应用信息 → ⋮ → 允许受限制的设置**。
3. **登录 Tailscale。** 开启 MagicDNS 和 HTTPS 证书。云端连接器还要在 tailnet 策略里开启 **Public Funnel（公开漏斗）**。如果客户端在你的 tailnet 内部，选 **Tailnet Only（仅限 Tailnet）**把接口保持私有。等状态变成 **LIVE（已上线）**。
4. **配对智能体。** 把手机的 **MCP URL** 作为远程连接器加到客户端。看清请求的权限，只在与 MCP URL 同一 HTTPS 主机的 DroidPod 授权页输入六位配对码。**切勿把配对码粘贴到聊天里。**
5. **检查连接。** 让智能体调用 `phone_status`。如果授予了控制权限，解锁手机试试下面这句。

> 打开我手机上的计算器，算 123 × 456，把结果读给我。

应该看到 **56,088**。Tailscale 策略示例、各客户端说明和回调被拦的帮助，见[完整设置指南](docs/setup.md)。

<details>
<summary>让智能体带你走完设置</summary>

把这段粘贴到能读取[智能体设置指南](docs/agent-setup.md)的聊天里。

```text
Read https://raw.githubusercontent.com/outsder/droidpod/main/docs/agent-setup.md and guide me through DroidPod setup one step at a time. I’ll enter the pairing code only on the consent page. Verify the connection with phone_status.
```

</details>

**已经连上了？** 把可选的 [DroidPod 技能](SKILL.md)装到智能体的技能目录，命名为 `droidpod/SKILL.md`，用于屏幕导航、通知内回复和中断恢复。

## 截图

<p align="center">
  <img src="docs/screenshots/droidpod-live.png" width="240" alt="DroidPod 首页：已上线状态横幅、暂停控制、六位配对码、设备与 Tailnet 标签、MCP URL、提示词按钮、已连接客户端、敏感应用保护和控制指示器">
  &nbsp;&nbsp;
  <img src="docs/screenshots/droidpod-settings.png" width="240" alt="DroidPod 设置：公开漏斗与仅限 Tailnet 切换、Tailscale 主机名、通知 Webhook 配置">
  &nbsp;&nbsp;
  <img src="docs/screenshots/oauth-consent.png" width="240" alt="浏览器 OAuth 授权页，要求输入六位配对码">
</p>

## 工作原理

```text
远程 MCP 客户端
       │  HTTPS · OAuth 2.0
       ▼
公开漏斗 或 仅限 Tailnet
       │
       ▼
安卓手机
  ├── 内嵌 Go 服务器     Tailscale、TLS、OAuth 和 MCP
  └── 安卓服务           读屏、点按、打字和通知
```

TLS 在手机上终止。内嵌服务器通过已认证加密的本地连接把请求传给安卓。智能体通常读取紧凑的文本树，需要视觉上下文时可以请求截图。

[查看架构与构建说明](docs/development.md)

## 安全与隐私

- **用专用手机。** 有控制权限的智能体能读消息、操作应用、发送回复。只在这台设备上放你愿意分享给智能体的账号。应用和通知里的文字也可能误导智能体。
- **看清授权页。** 只读权限包括屏幕和通知。控制权限还允许点按、打字、发消息等操作。
- **选择谁能连接。** 公开漏斗是默认项，会把接口暴露到互联网。仅限 Tailnet 把连接限制在你的 tailnet 内。两者都要求 OAuth 才能访问 MCP。
- **从手机上停止访问。** **暂停**在重启后仍拦截请求。**全部撤销**移除已配对客户端并使令牌失效。
- **知道保护的边界。** 敏感应用保护默认拦截已知的银行、验证和密码管理器应用。它识别不了浏览器里的银行网站。
- **Webhook 是可选的。** 开启后会把通知内容发到你配置的目的地。

## 文档

| 指南 | 内容 |
| --- | --- |
| [设置与故障排查](docs/setup.md) | 权限、Tailscale 策略、客户端设置和设备流 |
| [MCP 工具](docs/tools.md) | 全部 13 个工具、屏幕树、操作结果和安全检查 |
| [通知 Webhook](docs/webhook.md) | 应用过滤、载荷和签名验证 |
| [安全与隐私](docs/security.md) | OAuth 范围、配对、令牌有效期和数据保护 |
| [开发](docs/development.md) | 架构、测试、APK 构建、签名和发布 |
| [智能体设置指南](docs/agent-setup.md) | 带用户完成配对并验证连接 |
| [DroidPod 技能](SKILL.md) | 操作已连接手机、验证结果、从错误中恢复 |

## 已知限制

- DroidPod 解不了手机锁。唤醒屏幕取决于设备。
- 截图需要安卓 11 或更高版本。安卓 17 以下版本未测试。
- 部分厂商即使关了电池优化也限制后台服务。
- Webhook 投递不重试。

见[已测试设备](docs/setup.md#tested-on)和[其他限制](docs/setup.md#known-limitations)。

## 参与贡献

其他手机的反馈特别有用。[提交 issue](https://github.com/HyunSeob/droidpod/issues)，附上设备型号、安卓版本、网络模式和复现步骤。分享日志或截图前，删掉配对码、令牌和私人通知内容。

漏洞请通过私密 GitHub 安全公告报告，见 [SECURITY.md](SECURITY.md)。

## 许可证

[MIT](LICENSE) © 2026 HyunSeob

DroidPod 内嵌 [Tailscale](https://github.com/tailscale/tailscale)（BSD-3-Clause）。它与 Tailscale Inc.、Anthropic、OpenAI、Meta、xAI 或 Kakao 无关联，也未获其背书。本仓库提到的产品名称是各自所有者的商标。
