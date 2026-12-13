# DroidPod（中文说明）

把一台备用安卓手机变成远程 MCP 服务器：AI 智能体可以读屏幕、读通知，
经你批准后还能点按、输入、打开应用和回复通知。

- 一个 APK 搞定：不用电脑、不用云中继、不用 root、不用 Shizuku。
- 手机内嵌 Tailscale（`tsnet`），通过 Public Funnel（公网）或
  Tailnet Only（仅自己的 tailnet）提供 HTTPS 入口。
- 连接走 OAuth 2.0（PKCE S256 / 设备授权流程），配对要输手机上显示的
  6 位配对码，没有静态令牌可偷。

英文原版说明见 [README.md](README.md)，详细文档在 `docs/` 目录。

## 安装步骤

准备：一台 **arm64、安卓 9 或更新**的备用机、一个
[Tailscale](https://tailscale.com) 账号、一个支持远程 MCP
（Streamable HTTP + OAuth）的客户端。

1. **装 APK**：在手机上打开上游的
   [Install & connect](https://github.com/outsder/droidpod/releases/latest)，
   或从 [GitHub Releases](https://github.com/outsder/droidpod/releases/latest)
   下载 APK 和校验和后安装。
2. **过应用内检查**：允许通知、无障碍（Accessibility）、通知使用权，
   并把 DroidPod 排除出电池优化。安卓 13+ 可能要先在
   「应用信息 → ⋮ → 允许受限设置」里放行。
3. **登录 Tailscale**：在 tailnet 里开启 MagicDNS 和 HTTPS 证书；
   云端连接器还要在策略里开启 **Public Funnel**；客户端在自己
   tailnet 内的话，选 **Tailnet Only** 更私密。等状态变成 **LIVE**。
4. **配对智能体**：把手机上显示的 **MCP URL** 加到客户端。
   浏览器会打开 DroidPod 的授权页（与 MCP URL 同一个 HTTPS 主机），
   核对权限后，只在这一页输入 6 位配对码。
5. **验连接**：让智能体调用 `phone_status`。给了控制权限的话，
   解锁手机试一句「打开计算器，算 123 × 456 并读出结果」，应得 **56,088**。

## 配对时只给只读权限

两种权限（scope）：

| 权限 | 能做什么 |
| --- | --- |
| `phone:read`（只读） | 读屏幕、应用列表和通知；不能点按、输入、打开应用或回复 |
| `phone:control`（控制，含只读） | 上面全部，外加操作手机 |

- 授权页会用中文写清这次批准到底给了什么，批准前先看「权限」一栏。
- **设备授权流程默认只读**；要控制必须在配对时明确请求 `phone:control`。
- 注意：普通授权码流程里，客户端**不写 scope 会默认拿到全部权限**。
  想只读，就让客户端明确请求 `phone:read`，或走设备授权流程；
  授权页显示了控制权限而你只想给只读时，直接拒绝、改好再配对。
- 先只读跑一周、确认没问题再考虑给控制，是稳妥的顺序。

## 安全提醒

- **只装备用机**。给了控制权限的智能体能读消息、操作应用、发回复。
  主力机、装着银行和主力社交账号的手机不要装；备用机上只放你愿意
  让智能体看的账号。应用和通知里的文字也可能误导智能体。
- **配对码不外发**。6 位配对码只输在 DroidPod 自己的授权页上，
  不要贴进聊天、不要发给任何人、不要写进截图和日志。只批准你自己
  发起的请求；设备授权流程还要核对请求码和智能体里显示的一致。
- **随时能停**：应用里点 **Pause（暂停）** 立即挡住所有请求，
  重启后仍保持暂停，点 Resume 才恢复；**Revoke All（全部撤销）**
  删除所有已配对客户端和令牌，旧令牌立刻失效。不用时就暂停，
  怀疑出问题就全部撤销再重新配对。
- 敏感应用防护默认挡住已知的银行、验证器、密码管理器应用，
  但认不出浏览器里打开的银行网页，别把它当万能盾。
- 通知 webhook 是可选项，开启后通知内容会发到你填的地址，
  不需要就别开。

## 与上游的关系

本仓库是上游 [HyunSeob/droidpod](https://github.com/HyunSeob/droidpod)
的本地 fork，在上游代码基础上做了中文汉化（授权页、错误提示和本说明），
协议字段、scope 名和逻辑未改动。

上游以 [MIT](LICENSE) 协议发布（© 2026 HyunSeob），内嵌
[Tailscale](https://github.com/tailscale/tailscale)（BSD-3-Clause）。
DroidPod 与 Tailscale Inc.、Anthropic、OpenAI、Meta、xAI、Kakao
均无隶属或背书关系。问题反馈和安全漏洞请走上游仓库的
issue / 私密 security advisory，提交前删掉配对码、令牌和通知内容。
