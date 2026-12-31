# 更新日志

最新版本放在最前面。发布新版本时，在顶部增加版本段落，同时提高版本号和 versionCode；更新内容使用 Markdown 编写，小节标题使用三级标题。

## 1.3.4
versionCode: 10034

修复 Issue #4（桌面卸载删错分身）与 Issue #5（小米 10 Pro / cmi 适配）。

- Issue #4：com.miui.home 新增 LauncherUninstall：桌面卸载 extra 分身（998..991）时改走 `deletePackageAsUser(..., id, 4)`，只删该 user 的包，不再误删 999；999 图标与 user 0 原始图标（连带删 999）行为不变。ProfileBackend 的 instances 增加 registry 自愈：`app.<id>.<pkg>` 对应包已卸载时自动清掉。
- Issue #5：新增小米 10 Pro（cmi）OS1.0.9.0.TJACNXM 适配：miui-framework.jar `MiuiSettings$XSpace.getSettingAppType` 与 miui-services.jar `XSpaceManagerServiceImpl.checkXSpaceControl` 追加 shape hash；新增 security.6（41 aliases / 47 bindings）与 management security.5（9 bindings）；NativePages 增加 pref.clear 兜底（cmi 的 PreferenceGroup 被 R8 裁掉 removeAll，改用 pref.count/get/remove 循环清理）。
- 兼容性检查：cmi / star / fuxi / HyperOS 1 / HyperOS 2 均 12/13 PASS（native N/A）。

## 1.3.3
versionCode: 10033

修复 Issue #3：小米 11 Ultra（star）MIUI 14 14.0.11 上创建分身报 `ServiceSpecificException code 6（Cannot add more profiles of type CLONE）`。

- 原因：MIUI 14 的 UserManagerService 配额检查走 `canAddMoreProfilesToUser -> getRemainingCreatableProfileCount -> getMaxUsersOfTypePerParent`，而全系统上限 `UserManager.getMaxSupportedUsers()` 默认 4（0+999 占 2 后只剩 2 个用户名额）。
- 修复：ProfileHook 追加配额兜底 Hook：`getMaxUsersOfTypePerParent`（两个重载）/ `getRemainingCreatableProfileCount` / `canAddMoreProfilesToUser` / `canAddMoreUsersOfType` 对 CLONE 类型返回 9 / true；`UserManager.getMaxSupportedUsers()` 提升到 `LIMIT+1`（10）。
- 兼容性检查：star / fuxi / HyperOS 1 / HyperOS 2 仍 12/13 PASS（native N/A）。

## 1.3.2
versionCode: 10032

修复 Issue #2：小米 11 Ultra（star）MIUI 14 14.0.11 上 UI Hook 失败（`ClassNotFoundException: miuix.preference.PreferenceCategory`）。

- `NativePages` 的「应用分身」分类 / 「最多创建 9 个分身」提示改用 `category()` 助手：先尝试 `miuix.preference.PreferenceCategory`，不存在时回退 `androidx.preference.PreferenceCategory`（star 的 SecurityCoreAdd 只有 androidx 版）。
- 兼容性检查结果不变：star / fuxi / HyperOS 1 / HyperOS 2 均 12/13 PASS。

## 1.3.1
versionCode: 10031

修复 Issue #1：小米 11 Ultra（star）MIUI 14 14.0.11 适配；模块作者信息更新为单走一个6。

- 新增 star（小米 11 Ultra）MIUI 14 14.0.11 适配：
  - miui-services.jar：`XSpaceManagerServiceImpl.checkXSpaceControl` 追加 star 的 shape hash（该版本用字段 PACKAGE_ALIPAY 判断支付宝，与 fuxi 14.0.32 语义相同、hash 不同）。
  - 新增 `security.5` profile（star SecurityCoreAdd.apk，29 methods / 42 aliases / 48 bindings）。
  - 新增 star 的 management profile（`security.4`，9 aliases）。
- 作者/维护者信息更新为 **单走一个6**（GitHub L0NE-6）：module.prop author、模块描述、关于页、致谢（保留 isxlan0 上游署名）、README、LICENSE（保留原版权声明并追加新行）。
- 兼容性检查：star / fuxi / HyperOS 1 / HyperOS 2 均为 12/13 PASS（native 为 N/A）。

## 1.3.0
versionCode: 10030

旧系统兼容完成版：补齐 SecurityCoreAdd 的 security 指纹（HyperOS 2 / HyperOS 1 / MIUI 14）与 MIUI 14 的 management 指纹。

- 新增 security.2 / security.3 / security.4 三个 profile（SecurityCoreAdd.apk）：HyperOS 2 绑定 69 别名（75 bindings）、HyperOS 1 绑定 67 别名（73 bindings）、MIUI 14 绑定 42 别名（48 bindings）。
- 新增 MIUI 14 management profile（security.3）：9 别名绑定（packages / load / row.bind / 列表字段）。
- 代码兼容：SecurityUi 的 stock.change 接受 MIUI 14 的 4 参重载；dialog.icon 仅在无参重载存在时调用（MIUI 14 是 setIconAttribute(int)）；AccountResetUi 在 reset.kind 缺失时跳过；ManagementHooks.moveClones 在 from==to（MIUI 14 单列表）时直接返回。
- 兼容性检查：MIUI 14 / HyperOS 1 / HyperOS 2 均为 12/13 PASS（native 为 N/A：旧 ROM 无 libhyper_os_*）。
- 维护说明：本仓库由单走一个6（[L0NE-6](https://github.com/L0NE-6)）维护，基于 isxlan0 上游。

## 1.2.9
versionCode: 10029

旧系统兼容版（MIUI 14 / 澎湃 OS 1 / 澎湃 OS 2）。

- 兼容范围扩到 SDK 33–37（MIUI 14 / 澎湃 OS 1–4）：framework.jar / services.jar / miui-framework.jar / miui-services.jar 追加三代旧 ROM 的实测方法指纹（shape hash）。
- 可选 Hook 兼容：isHideApp、removeLaunchSecurityProtection、ActivityStarterImpl.resolveXSpaceIntent、SpaAppBridgeActivity、hasInteractAcrossUsersPermission 等在旧 ROM 缺失时自动跳过或回退。
- resolveXSpaceIntent / resolveActivity 支持 MIUI 14 的 9 参 / 7 参重载；removeAutomaticZenRules 按各 ROM 签名回退；ProfileStartup 在 isUserVisible 缺失时以 isUserUnlocked 为准。
- 旧 ROM 无 libhyper_os_* 系统库时自动跳过原生库覆盖（纯 Java Hook 模式）；旧 SDK 下 SecurityCoreAdd / SecurityCenter 指纹绑定失败降级不中止。
- 新增 HyperOS 1 / HyperOS 2 的应用管理列表（management）指纹 profile。
- CI：OtaHookContracts 将旧 ROM 缺失依赖标为可选；check_ota_matrix 的 platform 接受 SDK 33–37、无原生库时 native 记 N/A；verify_package.py 跨平台。
- 已知未完成：SecurityCoreAdd 的 security 指纹（60 别名）未适配 → 旧 ROM 上 XSpace 设置页 / 选择器 UI 不生效；MIUI 14 的 management 未适配。详见 docs/适配改造-记录.md。

## 1.2.8
versionCode: 10028

本地定制 9 分身版（上游 isxlan0/MiAppRepeatedlyPass，作者 Xiao Lan；本版非上游正式版）。

- 修复应用 4（user 997）起分身闪退、改名不生效的问题（999 / 998 原本正常，997 及之后的 996–991 一并修复）。
- 适配澎湃 OS 3.0（HyperOS 3.0，SDK 36），同时保留 SDK 37 支持。
- 9 分身（999 + 998–991，共 9 个分身，连同主应用 10 份）源码同步进仓库；此前 9 分身逻辑仅存在于已发布 ZIP 的二进制中，仓库源码仍为上游 3 分身版。
- 构建脚本支持 Linux（JDK 21 / Android SDK build-tools 36.0.0 / platform android-36 / NDK r27d，路径可由 ANDROID_HOME、JAVA_HOME、NDK_HOME 指定），保留 Windows 兼容。

## 1.0.8
versionCode: 10008

- 修复了分身APP部分权限无法给予的bug
- 修复了授权登录回调异常的bug

## 1.0.7
versionCode: 10007

- 再次尝试优化规则，尝试适配更多机型

## 1.0.6
versionCode: 10006

- 尝试优化规则，尝试适配更多机型

## 1.0.5
versionCode: 10005

- 修复桌面动态扫描BUG。
- 修复打开时显示未激活BUG。
- 新增状态提示
- 移除 LSP 模块页面中过时的“已知问题”说明。

## 1.0.4
versionCode: 10004

- 新增Magisk模块与XP模块的动态扫描支持
- 新增挂载前的系统库检查
- 修复 Xiaomi 15 Ultra OS4.0.4.0.XOACNXM 安装失败的问题。
- 安装日志增加设备、系统、Root、LSPosed 和模块版本完整诊断。
- 迁移至 libxposed API 102，不再支持 legacy，升级后需重启。
- 应用内显示激活状态、框架版本和 API；模块简介动态显示运行状态或失败原因。

- 该版本存在非常多BUG，请不要使用

## 1.0.3
versionCode: 10003

- 移除安装器对 Hybrid Mount 的强制检查，可自由使用其他元模块。

## 1.0.2
versionCode: 10002

- 修复分身通知管理，并接入系统设置作用域。
- 修复分身搜索、权限管理及相关页面的跳转。

## 1.0.1
versionCode: 10001

- 安装时扫描当前 ROM，自动生成 Java 方法、资源和原生库的适配配置。
- 完善自动适配、安装步骤和设备反馈说明。

## 1.0.0
versionCode: 10000

- 发布 MiApp XSpace，统一模块 ID 与 Hook APK 包名。
- 在系统自带分身之外提供两个分身位置。
- 增加独立的模块关于页面。
