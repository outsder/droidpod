package main

import (
	"net/http"
	"os"
	"strings"
)

// Consent-page language: Simplified Chinese or English. The Chinese string
// is the key, like the Android side; an untranslated string stays Chinese.
//
// Precedence: ?lang=zh|en on the page URL, then the browser's
// Accept-Language, then DROIDPOD_LANG (the app's effective language, set by
// TsSupervisor), then Chinese.
func langOf(r *http.Request) string {
	if r != nil {
		switch strings.ToLower(r.URL.Query().Get("lang")) {
		case "zh", "zh-cn":
			return "zh"
		case "en", "en-us":
			return "en"
		}
		al := strings.ToLower(r.Header.Get("Accept-Language"))
		if strings.HasPrefix(al, "zh") {
			return "zh"
		}
		if strings.HasPrefix(al, "en") {
			return "en"
		}
	}
	if os.Getenv("DROIDPOD_LANG") == "en" {
		return "en"
	}
	return "zh"
}

func tr(lang, zh string) string {
	if lang != "en" {
		return zh
	}
	if en, ok := enText[zh]; ok {
		return en
	}
	return zh
}

var enText = map[string]string{
	"。": ".",
	"此客户端没有发送 PKCE 代码挑战。DroidPod 只接受使用 S256 方法的 PKCE 连接；请更新 MCP 客户端后重试。": "This client did not send a PKCE code challenge. DroidPod only accepts connections that use PKCE with the S256 method; update the MCP client and try again.",
	"此客户端请求了不受支持的 PKCE 方法。DroidPod 只接受 S256 方法；请更新 MCP 客户端后重试。":          "This client asked for an unsupported PKCE method. DroidPod only accepts the S256 method; update the MCP client and try again.",
	"此客户端发送的 PKCE 代码挑战不是有效的 S256 值，因此无法批准此请求。":                           "This client sent a PKCE code challenge that is not a valid S256 value, so the request cannot be approved.",
	"<h1>此连接未获批准</h1></div>\n<p>":   "<h1>This connection was not approved</h1></div>\n<p>",
	"<h1>连接到 DroidPod</h1></div>\n": "<h1>Connect to DroidPod</h1></div>\n",
	"</strong> 想连接到这台安卓手机。批准后，":     "</strong> wants to connect to this Android phone. If you approve, ",
	"<dl>\n<dt>客户端</dt><dd>":        "<dl>\n<dt>Client</dt><dd>",
	"<dt>请求码</dt><dd>":              "<dt>Request code</dt><dd>",
	"<dt>返回地址</dt><dd>":             "<dt>Returns to</dt><dd>",
	"<dt>权限</dt><dd>":               "<dt>Permissions</dt><dd>",
	"<button style=\"background:#353d47\" name=\"deny\" value=\"1\" formnovalidate>拒绝</button>": "<button style=\"background:#353d47\" name=\"deny\" value=\"1\" formnovalidate>Decline</button>",
	"设备授权流程": "Device Flow",
	"秒":      "second",
	"分钟":     "minute",
	"无法读取此请求。请回到你要连接的应用，重新开始。":                                 "This request could not be read. Go back to the app you are connecting and start again.",
	"此客户端尚未在 DroidPod 注册。请从你的 MCP 客户端移除 DroidPod 服务器，重新添加后再试。": "This client is not registered with DroidPod. Remove the DroidPod server from your MCP client, add it again, and retry.",
	"此请求将返回到客户端未注册的地址，因此无法批准。":                                 "This request would return to an address the client did not register, so it cannot be approved.",
	"返回地址无效。":            "The return address is not valid.",
	"错误次数太多，配对已暂时锁定，请在 ": "Too many incorrect codes. Pairing is locked for now; try again in ",
	"后重试。":               ".",
	"手机没有提供配对码。请确认 DroidPod 应用正在运行，然后重试。":            "The phone did not provide its pairing code. Make sure the DroidPod app is running, then try again.",
	"配对码不匹配。请核对 DroidPod 应用里显示的 6 位配对码后重试。":          "That pairing code does not match. Check the 6-digit code shown in the DroidPod app and try again.",
	"DroidPod 已在手机上暂停。":                              "DroidPod is paused on the device.",
	"DroidPod 目前已在手机上暂停。打开 DroidPod 应用点「恢复」，才能重新连接。": "DroidPod is currently paused on the phone. Open the DroidPod app and tap Resume to allow connections again.",
	"请先为设备授权流程注册。":                                   "Register for the device grant first.",
	"待处理的请求太多。":                                      "Too many pending requests.",
	"配对已暂停":                                          "Pairing paused",
	"连接到 DroidPod":                                   "Connect to DroidPod",
	"<form method=\"get\" action=\"/oauth/verify\"><label for=\"request\">智能体给你的请求码</label><input type=\"text\" id=\"request\" name=\"user_code\" required pattern=\"[A-Za-z2-7]{4}-?[A-Za-z2-7]{4}-?[A-Za-z2-7]{4}\" maxlength=\"14\" style=\"font-size:16px;letter-spacing:.08em\" placeholder=\"XXXX-XXXX-XXXX\"><button>查看请求</button></form>": "<form method=\"get\" action=\"/oauth/verify\"><label for=\"request\">Request code from your agent</label><input type=\"text\" id=\"request\" name=\"user_code\" required pattern=\"[A-Za-z2-7]{4}-?[A-Za-z2-7]{4}-?[A-Za-z2-7]{4}\" maxlength=\"14\" style=\"font-size:16px;letter-spacing:.08em\" placeholder=\"XXXX-XXXX-XXXX\"><button>Review request</button></form>",
	"无法读取请求": "Cannot read request",
	"请重试。":   "Try again.",
	"请求无效":   "Invalid request",
	"请求不可用":  "Request unavailable",
	"请核对请求码，或在你的智能体里重新发起连接。": "Check the request code or start a new connection in your agent.",
	"请求已拒绝":     "Request declined",
	"你可以关闭此页面。": "You can close this page.",
	"请求已批准":     "Request approved",
	"请回到你的智能体确认连接。你可以关闭此页面。":       "Return to your agent to confirm the connection. You can close this page.",
	"它可以读取并控制屏幕，还能读取和回复通知":         "it can read and control the screen, and read and reply to notifications",
	"它只能读取屏幕和通知，不能点按、输入、打开应用或回复通知": "it can read the screen and notifications, but cannot tap, type, open apps or reply",
	"设备端直连 TLS": "Direct TLS on device",
	"只批准你自己发起的请求。请核对上方请求码与你的智能体里显示的一致。": "Only approve requests you started yourself. Check the request code above matches the one your agent shows.",
	"配对码": "Pairing code",
	"输入手机上 DroidPod 应用里显示的 6 位配对码。": "Enter the 6-digit pairing code shown in the DroidPod app on the phone.",
	"批准并连接":     "Approve and connect",
	"拒绝":        "Deny",
	"智能体给你的请求码": "Request code from your agent",
	"查看请求":      "View request",
}
