# 鸿蒙 NEXT（纯血鸿蒙）打包签名说明

> 现状：本工程已在本机（DevEco Studio 26.0.1 / API 26）**编译通过**，产物
> `release\WenFanCloud-harmony-unsigned.hap`（约 335KB，未签名）。签名后即可安装。
>
> **HarmonyOS 4.2 及以下（含 EMUI、老鸿蒙）不能装 `.hap`**——它们是 AOSP 兼容层，只认 APK，
> 用 `release\WenFanCloud-android.apk`。`.hap` 只在 HarmonyOS NEXT（5.0/6.0）上运行。

包名已固定为 **`win.mcwfcc.wenfancloud`**（改包名会导致已签名的证书/Profile 失效，别乱改）。

## 为什么不能直接给你 .hap

`.hap` 必须用**你自己的华为开发者证书**签名才装得上，任何人（包括我）都无法代签。分两条路，任选一条。

---

## 路线 A：用 DevEco Studio 自动签名（最省事，推荐）

1. 用已登录的华为账号在下载中心下载 Windows 版 DevEco Studio（约 2.2GB，需登录）：
   https://developer.huawei.com/consumer/cn/deveco-studio/
2. 安装后打开本目录 `harmony/`（File → Open）。
3. 右上角 **Sign In**，用刚做好的华为账号登录。
4. 菜单 **File → Project Structure → Project → Signing Configs**，勾选 **Automatically generate signature**，等它自动申请证书与 Profile。
5. **Build → Build Hap(s)/APP(s) → Build Hap(s)**，产物在：
   `entry/build/default/outputs/default/entry-default-signed.hap`
6. 手机开开发者模式 + USB 调试，`hdc install entry-default-signed.hap`，或直接点运行。

> 首次自动签名会要求填一个"调试设备"的 UDID，命令：
> `hdc shell bm get --udid`

## 路线 B：给我签名材料，我用命令行出包

在 [AppGallery Connect](https://developer.huawei.com/consumer/cn/service/josp/agc/index.html) 里：

1. 我的项目 → 新建项目 → 新建应用，包名填 `win.mcwfcc.wenfancloud`，平台选 HarmonyOS。
2. 证书、APP ID 和 Profile → 证书 → 新建证书（调试证书即可），下载 `.cer`，并保管好同时生成的 `.p12` 与密码。
3. 同上页面 → Profile → 新建 Profile（调试），绑定上面那个证书，**必须勾选你的手机 UDID**，下载 `.p7b`。

然后把三样东西放好并告诉我路径：

```
harmony/signing/wenfan.p12        # 密钥库
harmony/signing/wenfan.cer        # 证书
harmony/signing/wenfan.p7b        # Profile
```

我写进 `build-profile.json5` 的 `signingConfigs` 后，用 `harmony\build-hap.ps1` 直接出
`release\WenFanCloud-harmony.hap`（同时会打 `.app`）。

## 命令行构建（两种路线都适用）

```powershell
# DevEco Studio 默认装在 C:\Program Files\Huawei\DevEco Studio
.\build-hap.ps1
```

脚本会：设好 `DEVECO_SDK_HOME` → `hvigorw --mode module -p product=default -p buildMode=release assembleHap` → 把 hap 复制到 `release\`。

## 注意

- HarmonyOS 4.x 及以下（老鸿蒙、EMUI）**不用这个工程**，直接装 `release\WenFanCloud-android.apk`。
- 签名证书和 Profile 有有效期（调试证书 1 年），过期需重新生成。
- 上传 AGC 商店需要 release 证书 + 正式 Profile，调试包只能自己装。