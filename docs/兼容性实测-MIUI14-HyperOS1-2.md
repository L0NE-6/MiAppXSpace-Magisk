# MiApp XSpace 在 MIUI 14 / HyperOS 1 / HyperOS 2 上的兼容性实测

测试时间：2026-12-24
测试方法：用仓库自带的 `extract_ota_file.py` / `audit_ota_matrix.py` 从官方完整卡刷包按需提取目标文件（不刷机），再用仓库自带的 `ci/check_ota_matrix.py`（生产同款识别规则 `java-patterns.properties` + `management-patterns.properties` + `NativePrepare`）跑兼容性检查。
数据目录：`build/ota-{miui14,hyperos1,hyperos2}/`

## 1. 结论

**三代旧系统全部不通过。** 三份 ROM 的检查结果完全一致：

| 检查项 | MIUI 14 | HyperOS 1 | HyperOS 2 |
| :--- | :---: | :---: | :---: |
| framework.jar | FAIL | FAIL | FAIL |
| miui-framework.jar | FAIL | FAIL | FAIL |
| miui-services.jar | FAIL | FAIL | FAIL |
| services.jar | FAIL | FAIL | FAIL |
| security (SecurityCoreAdd.apk) | FAIL | FAIL | FAIL |
| management (SecurityCenter.apk) | FAIL | FAIL | FAIL |
| settings (Settings.apk) | PASS | PASS | PASS |
| notification-helper | PASS | PASS | PASS |
| permissions-settings | FAIL | FAIL | FAIL |
| routing-system | FAIL | FAIL | FAIL |
| permissions-framework | FAIL | FAIL | FAIL |
| native (libhyper_os_*.so + MiuiHome) | ERROR | ERROR | ERROR |
| platform (要求 sdk==37) | UNVERIFIED (33) | UNVERIFIED (34) | UNVERIFIED (35) |

- 通过率：**2 / 12 项 PASS**（只有 settings 的 `BaseNotificationSettings->onCreate` 与 notification-helper 的 3 个 `NotificationFilterHelper` 方法签名对上）。
- 其余全部在**指纹识别阶段被拒**（"Framework method logic changed" / "Java recognition refused" / "Missing 1.0.8 hook dependencies"）。
- `native` 项 ERROR：三份 ROM 的 system / system_ext / product / mi_ext / vendor / odm 里**都不存在** `libhyper_os_security_public.so`、`libhyper_os_bundle_public.so`、`libhyper_os_bundle_private.dylib.so` 这三个库（这是 HyperOS 3/4 才有的）。
- 也就是说：即使只是把 SDK 门槛放开，这个模块在旧系统上也装不起来——Hook 需要的类/方法/字段/原生库全对不上。

## 2. 实测 ROM 清单

| 代号 | 机型 | 版本 | Android / SDK | 包大小 | 目标文件 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| miui14-fuxi | 小米 13 | V14.0.32.0.TMCCNXM | 13 / 33 | 6.62 GB | framework.jar 38.7MB、services.jar 21.5MB、miui-framework.jar 4.56MB、miui-services.jar 5.14MB、Settings.apk 126MB、SecurityCoreAdd.apk 17.4MB、MIUISecurityCenter.apk 62.7MB、MiuiHomeT.apk 24.9MB、MIUISecurityAdd.apk 30.7MB、build.prop ×4 |
| hyperos1-houji | 小米 14 | OS1.0.47.0.UNCCNXM（V816.0.47.0） | 14 / 34 | ~6 GB | framework.jar 42.3MB、services.jar 28.5MB、miui-framework.jar 5.35MB、miui-services.jar 6.4MB、Settings.apk 105MB、SecurityCoreAdd.apk 31.5MB、MIUISecurityCenter.apk 58.5MB、MiuiHome.apk 24.9MB、build.prop ×4 |
| hyperos2-houji | 小米 14 | OS2.0.215.0.VNCCNXM | 15 / 35 | 6.42 GB | framework.jar 44.6MB、services.jar 32.2MB、miui-framework.jar 8.88MB、miui-services.jar 8.88MB、Settings.apk 115MB、SecurityCoreAdd.apk 37.2MB、MIUISecurityCenter.apk 61.6MB、MiuiHome.apk 22.9MB、build.prop ×4 |

所有提取文件均通过 payload operation SHA-256 校验 + JAR/APK ZIP CRC 校验（仓库 `extract()` 逻辑）。

## 3. 失败点（按检查项）

### framework.jar（18 个要求方法，全部存在，但 3 个字节码形状不符）
- `Landroid/app/ApplicationPackageManager;->getUserBadgedIcon(Landroid/graphics/drawable/Drawable;Landroid/os/UserHandle;)Landroid/graphics/drawable/Drawable;` — 三版均 shape mismatch
- `Landroid/os/IUserManager$Stub;->onTransact(ILandroid/os/Parcel;Landroid/os/Parcel;I)Z` — shape mismatch（HyperOS 1/2 经自写扫描确认）
- `Landroid/util/IconDrawableFactory;->getBadgedIcon(Landroid/content/pm/PackageItemInfo;Landroid/content/pm/ApplicationInfo;I)Landroid/graphics/drawable/Drawable;` — shape mismatch
- 11 个字段、9 个类全部存在且 flags 一致。

### services.jar（15 个要求方法，全部存在，但 5 个字节码形状不符）
- `LauncherAppsService$LauncherAppsImpl;->getLauncherActivities(...)` — 三版均 mismatch
- `UserManagerService;->createUserInternalUnchecked(Ljava/lang/String;Ljava/lang/String;IIZ[Ljava/lang/String;Ljava/lang/Object;)Landroid/content/pm/UserInfo;` — HyperOS 1/2 mismatch
- `UserManagerService;->getUserInfo(I)Landroid/content/pm/UserInfo;` — HyperOS 1/2 mismatch
- `ActivityTaskManagerService;->getRecentTasks(III)Landroid/content/pm/ParceledListSlice;` — HyperOS 1/2 mismatch
- `ActivityTaskManagerService;->getTasks(IZZI)Ljava/util/List;` — HyperOS 1/2 mismatch

### miui-framework.jar
- MIUI 14：`Landroid/provider/MiuiSettings$XSpace;->getAskType(Landroid/content/Context;Ljava/lang/String;)I` shape mismatch
- HyperOS 1：同 `getAskType` mismatch
- HyperOS 2：`Landroid/provider/MiuiSettings$XSpace;->getSettingAppType(Ljava/lang/String;)Ljava/lang/String;` mismatch

### miui-services.jar
- 三版：`Lcom/miui/server/xspace/XSpaceManagerServiceImpl;->getResolverActivity(Landroid/content/Intent;Ljava/lang/String;ILjava/lang/String;)Landroid/content/Intent;` mismatch
- HyperOS 2 另有：`checkXSpaceControl(...)`、`resolveXSpaceIntent(...)` mismatch；`isHideApp(Ljava/lang/String;)Z` **方法不存在**
- HyperOS 1：`resolveXSpaceIntent` mismatch

### security（SecurityCoreAdd.apk 的 Hook 指纹）
- MIUI 14：`No compatible Java method: stock.user`（连 `stock.user` 方法形状都对不上）
- HyperOS 1：`No compatible Java method: stock.change`
- HyperOS 2：`No compatible Java method: stock.change`

### management（SecurityCenter.apk）
- 三版：`No compatible Java method: packages`

### permissions-settings / routing-system / permissions-framework（1.0.8 新增 Hook 的依赖契约）
- MIUI 14：缺 `AppInfoBase->hasInteractAcrossUsersFullPermission()Z`、`SpaAppBridgeActivity`（MIUI 14 没有这个类）；缺 `ActivityStarterImpl->resolveXSpaceIntent`、`XSpaceManagerServiceImpl->resolveActivity`
- HyperOS 1：缺 `hasInteractAcrossUsersFullPermission`、`SpaAppBridgeActivity$Companion->getDestinationForApp`；缺 `ActivityStarterImpl->resolveXSpaceIntent`
- HyperOS 2：缺 `AppInfoBase->hasInteractAcrossUsersFullPermission()Z`；缺 `ActivityStarterImpl->resolveXSpaceIntent`
- 三版 permissions-framework 均缺：`NotificationManagerService$Stub->this$0`、`Intent->removeLaunchSecurityProtection()V`、`ZenModeHelper->removeAutomaticZenRules(...)Z`

### native
- 三版均报：`Expected exactly one libhyper_os_bundle_public.so, found 0`
- 三份 ROM 全盘索引（system 约 2000 项、system_ext 约 2000 项、product、mi_ext、vendor、odm）里均无 `libhyper_os_*`，只有无关的 `libhypervisor.dylib.so`
- 桌面 APK：MIUI 14 叫 `MiuiHomeT.apk`（product/priv-app/MiuiHomeT/），HyperOS 1/2 叫 `MiuiHome.apk`（product/priv-app/MiuiHome/）——文件名都不同，`MiuiHome.apk` 在 MIUI 14 上不存在

## 4. 对"能不能适配"的含义

1. **不是放开 SDK 门槛就能用**：三版旧系统在 Java 方法指纹、SecurityCore/手机管家 UI 指纹、Hook 依赖契约、原生库上全部对不上，属于"整套适配规则要重做"。
2. **"适配澎湃 3.0/4.0 所有机型"本身也不成立**：仓库的识别规则是对具体 ROM 固件指纹（字节码 hash / 指令形状 / 资源 id）匹配的；上游 README 只声明在小米 Pad 8 Pro、小米 17 Pro（OS4.0.6.0）实测过，`check_ota_matrix.py` 里 platform 还要求 `sdk == 37`。同一个大版本不同机型/不同小版本，方法形状变了同样会被拒。
3. **要适配旧系统要做的事**：拿目标 ROM 用这套工具链跑出 `compatibility.json` → 对每个 FAIL 项补规则（`java-patterns.properties` 的 shape hash、`management-patterns.properties`、`NativePatterns.java` 的指令形状、`dart_badge.cpp` 的桌面指令补丁、`runtime_titles.cpp` 的对象布局偏移）→ 没有 `libhyper_os_*` 的版本还要重写 native 转发库方案 → 放开 SDK 门禁 → 真机验证 → 重跑回归。三版旧系统各自都要做一遍，且 MIUI 14 连 XSpace 实现（`SpaAppBridgeActivity`、`stock.user` 等）都不同，工作量最大。

## 5. 复现命令

```sh
cd <仓库根目录>
# 列表文件（每行 "<label> <url>"）
cat docs/ota-list-miui14.txt   # miui14-fuxi https://bn.d.miui.com/V14.0.32.0.TMCCNXM/miui_FUXI_V14.0.32.0.TMCCNXM_862e1d10a2_13.0.zip
cat docs/ota-list-hyperos1.txt # hyperos1-houji https://bn.d.miui.com/OS1.0.47.0.UNCCNXM/miui_HOUJI_OS1.0.47.0.UNCCNXM_1570ac24a8_14.0.zip
cat docs/ota-list-hyperos2.txt # hyperos2-houji https://cdnorg.d.miui.com/OS2.0.215.0.VNCCNXM/houji-ota_full-OS2.0.215.0.VNCCNXM-user-15.0-aebb1dbf56.zip
# 提取（需 dump.erofs 1.8.3+ 带 --cat；本机在 /path/to/dump.erofs）
python3 ci/audit_ota_matrix.py --list docs/ota-list-hyperos2.txt --output build/ota-hyperos2 \
  --dump-erofs /path/to/dump.erofs --workers 1 --max-download-mib 1024
# 检查（JDK）
python3 ci/check_ota_matrix.py --fixtures build/ota-hyperos2 --workers 1
```
