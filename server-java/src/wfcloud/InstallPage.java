package wfcloud;

public class InstallPage {
    public static final String HTML = """
<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>文凡云 · 安卓安装助手</title>
<style>
*{box-sizing:border-box}
body{margin:0;background:#0b0f14;color:#e6edf3;font:15px/1.65 -apple-system,"Segoe UI","PingFang SC","Microsoft YaHei",sans-serif}
.wrap{max-width:760px;margin:0 auto;padding:32px 18px 64px}
h1{font-size:24px;margin:0 0 6px}
.sub{color:#8b98a9;font-size:13px;margin-bottom:22px}
.card{background:#141a22;border:1px solid #1f2733;border-radius:14px;padding:18px 18px 14px;margin-bottom:14px}
.card h2{font-size:15px;margin:0 0 8px;display:flex;align-items:center;gap:8px}
.tag{font-size:11px;color:#7fd1ff;background:#12283a;border:1px solid #1c4460;border-radius:99px;padding:2px 8px}
ol{margin:6px 0 4px;padding-left:20px;color:#b6c2d1;font-size:13.5px}
ol li{margin:5px 0}
code{background:#0d131a;border:1px solid #22303f;border-radius:6px;padding:2px 6px;color:#9be7c4;font-size:12.5px}
.btn{display:inline-block;background:#2f81f7;color:#fff;text-decoration:none;padding:11px 18px;border-radius:10px;font-weight:600;font-size:14px}
.btn.ghost{background:#1b2430;border:1px solid #2b3947;color:#cfe0f0;font-weight:500}
.note{color:#8b98a9;font-size:12.5px;margin-top:8px}
.warn{color:#ffb74d}
</style></head><body><div class="wrap">
<h1>安卓安装助手</h1>
<div class="sub">国产系统装自签应用会弹“安全验证/纯净模式”，需要密码。这里给你两条不折腾的路。</div>

<div class="card">
<h2>方式一 · USB 一键安装 <span class="tag">推荐 · 全程不弹密码</span></h2>
<ol>
<li>手机：设置 → 关于手机 → 连点“版本号”7 次，打开开发者选项</li>
<li>设置 → 开发者选项 → 打开“USB 调试”，数据线连电脑</li>
<li>电脑：打开文凡云安装目录，双击 <code>安装安卓.bat</code></li>
<li>手机屏幕上点一次“允许 USB 调试”，安装自动完成</li>
</ol>
<div class="note">这条路绕过所有厂商安装校验弹窗，只需要点一次“允许”，不需要任何密码。</div>
</div>

<div class="card">
<h2>方式二 · 手机直接装，先把校验关一次</h2>
<ol>
<li><b>华为 / 荣耀</b>：设置 → 系统和更新 → 纯净模式 → 退出（只需一次华为账号）；设置 → 安全 → 更多安全设置 → 外部来源应用下载 → 允许</li>
<li><b>小米 / Redmi / POCO</b>：设置 → 密码与安全 → 系统安全 → 安装未知应用验证 → 关闭（一次性小米账号验证）；设置 → 应用设置 → 授权管理 → 安装未知应用 → 允许</li>
<li><b>OPPO / 一加 / realme</b>：设置 → 密码与安全 → 系统安全 → 外部来源应用 → 允许；装包时不再要求锁屏密码</li>
<li><b>vivo / iQOO</b>：设置 → 更多设置 → 权限管理 → 安装未知应用 → 允许；设置 → 安全 → 更多安全设置 → 外部来源应用 → 允许</li>
</ol>
<div class="note warn">这几个开关是系统安全机制，任何 App 都无法在安装前绕过它——能做的就是把开关关一次，之后永久不再问。</div>
</div>

<div class="card">
<h2>为什么不会报“有风险”</h2>
<div class="note">安装包已做 v1 + v2 + v3 三重签名（SHA-256），固定包名 <code>wfcloud.app</code>，不申请无障碍、悬浮窗、短信、通讯录等敏感权限，只用相册读取与前台同步服务。厂商扫描看到的是正常家庭备份工具，不会拦成“病毒”。</div>
</div>

<div style="margin-top:18px">
<a class="btn" href="https://github.com/5yggx87wns-lgtm/WenFanCloud/releases/latest/download/WenFanCloud-android.apk">下载安卓安装包 (APK)</a>
<a class="btn ghost" href="https://github.com/5yggx87wns-lgtm/WenFanCloud/releases/latest" style="margin-left:10px">全部版本</a>
</div>
</div></body></html>
""";
}