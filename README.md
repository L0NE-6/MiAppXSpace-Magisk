<div align="center">

<sub><strong>L0NE-6 · XSPACE SIGNAL</strong></sub>

# 🧩 MiApp XSpace · 9 分身模块

**小米 / 澎湃 OS 系统级应用多开（libxposed API 102）· 最多 9 个分身 · 自定义分身名 · SDK 33–37**

> 当前版本：**v1.3.4**（2026-12-31） · 基于上游 [isxlan0/MiAppRepeatedlyPass](https://github.com/isxlan0/MiAppRepeatedlyPass) 的 9 分身定制版
> 维护者：**单走一个6**（[L0NE-6](https://github.com/L0NE-6)）

<img src="https://img.shields.io/badge/Android-13%20%E2%80%93%2017%20(SDK%2033%E2%80%9337)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 13-17" />
<img src="https://img.shields.io/badge/libxposed-API%20102-7C4DFF?style=for-the-badge" alt="libxposed API 102" />
<img src="https://img.shields.io/badge/Root-Magisk%20%7C%20KernelSU-00AF9A?style=for-the-badge" alt="Magisk / KernelSU" />
<img src="https://img.shields.io/badge/Arch-arm64-v8a-FF6F00?style=for-the-badge" alt="Arch arm64-v8a" />
<img src="https://img.shields.io/badge/License-MIT-F472B6?style=for-the-badge" alt="License MIT" />
<img src="https://img.shields.io/badge/Based%20on-isxlan0%2FMiAppRepeatedlyPass-2088FF?style=for-the-badge&logo=github" alt="Based on upstream" />

[速览](#overview) · [能力](#capabilities) · [原理](#how) · [兼容性](#compat) · [安装](#install) · [结构](#structure) · [构建](#build) · [限制](#limits) · [测试](#tests) · [日志](CHANGELOG.md)

</div>

---

<a id="overview"></a>
## ✨ 30 秒速览

| 维度 | 说明 |
| :--- | :--- |
| **做什么** | 把小米 / 澎湃 OS 自带的「应用双开」从 1 个分身（user 999）扩到 **9 个**（999 + 998…991，连同主应用共 10 份），并支持自定义分身名称。 |
| **原理** | Android 原生 `CLONE` profile（`android.os.usertype.profile.CLONE`）+ libxposed API 102 Hook：system_server、桌面、安全核心、手机管家、设置、SystemUI。 |
| **输入** | KernelSU / Magisk 刷入模块 ZIP；LSPosed 启用模块并勾选 6 个作用域。 |
| **输出** | 系统「应用双开」页面可创建 / 管理 9 个分身；桌面显示「应用 2 … 应用 10」；支持重命名。 |
| **兼容** | Android 13–17（SDK 33–37）：MIUI 14 / 澎湃 OS 1 / 2 静态检查 **12/13 PASS**（`native` N/A）；澎湃 OS 3/4 完整支持。 |
| **成功判据** | `ci/check_ota_matrix.py` 全 PASS；真机创建分身、启动路由、改名生效。 |

## ✨ 这是什么

把小米 / 澎湃 OS 自带的「应用双开」从 1 个分身扩到 **9 个**，并补上旧系统（MIUI 14 / 澎湃 OS 1 / 2）的兼容适配：

- 基于 Android 原生 `CLONE` profile，保留原包名和签名，各分身独立用户空间与数据；
- Xposed（libxposed API 102）Hook `system_server` / 系统桌面 / 安全核心组件 / 手机管家 / 设置 / SystemUI；
- 通过系统「应用双开」页面创建和管理，支持**自定义分身名称**；
- 本仓库由单走一个6（[L0NE-6](https://github.com/L0NE-6)）维护，基于上游 [isxlan0/MiAppRepeatedlyPass](https://github.com/isxlan0/MiAppRepeatedlyPass)（作者 Xiao Lan）的 9 分身定制版，在其之上补齐旧系统指纹与兼容层。

<a id="capabilities"></a>
## 🚀 核心能力

| 能力 | 说明 |
| :--- | :--- |
| 🧬 **9 分身** | 系统 999 + 模块 998…991，固定槽位不重排；`CloneSlots` / `CloneRegistry` 统一管理 |
| 🛡️ **配额与分配** | Hook `UserTypeDetails.getMaxAllowed*` 把配额提到 9；`createUserInternalUnchecked` 只放行受控的保留 ID（`pending.*` + `0x800000` flag） |
| 🧭 **启动路由** | `XSpaceManagerServiceImpl.checkXSpaceControl` / `resolveXSpaceIntent` 接管分身选择器；`XSpaceUserHandle.canCrossUser` 放行跨分身跳转 |
| 🏷️ **图标与标题** | `ClientHook` / `DisplayHooks` 给分身改标签、去角标、改任务标题；`LauncherRename` + `CustomNames` 支持自定义名称（桌面 TSV + 广播） |
| 🧩 **安全核心 UI** | `SecurityUi` 在「应用双开」页面接入 9 个分身的管理入口、重命名对话框、选择器对话框（SecurityCoreAdd 指纹 profile） |
| 📋 **手机管家列表** | `ManagementHooks` 在「应用管理」里显示分身应用（SecurityCenter 指纹 profile） |
| 🔔 **设置权限 / 通知** | `PermissionSettingsHooks` / `NotificationHooks` 让分身页的权限、通知、勿扰规则按分身用户生效 |
| 🧱 **系统库转发** | 澎湃 OS 3/4 上由 `prepare-system` 提取 ROM 的 `libhyper_os_*` 并挂载转发库；旧 ROM 无这些库时自动跳过（纯 Java Hook 模式） |
| 🧪 **静态回归** | `ci/check_ota_matrix.py` 用生产同款指纹规则对 ROM 做静态兼容检查；`ci/verify_package.py` 校验包结构 / 版本 / 签名 |

<a id="how"></a>
## 🧠 工作原理

```mermaid
flowchart LR
    subgraph UI["系统界面"]
        U1["安全核心 · XSpace 设置页 / 选择器"]
        U2["手机管家 · 应用列表"]
        U3["设置 · 权限 / 通知"]
        U4["桌面 · 图标标题 / 改名"]
    end

    subgraph HOOK["libxposed API 102 Hook"]
        SU["SecurityUi"]
        MH["ManagementHooks"]
        SH["PermissionSettingsHooks / NotificationHooks"]
        PH["ProfileHook · system_server<br/>配额 9 · 保留 ID · 路由"]
        PB["ProfileBackend · IUserManager 扩展事务"]
        DH["DisplayHooks / ClientHook<br/>标签 · 图标 · 任务标题"]
        LR["LauncherRename · 桌面<br/>改名广播 → TSV"]
    end

    REG[("clones.properties<br/>/data/system/miapp_xspace")]
    UMS["UserManagerService<br/>CLONE profile 999 + 998…991"]
    CLI["bin/miapp · ProfileControl<br/>create / remove / rename"]

    U1 --> SU
    U2 --> MH
    U3 --> SH
    U4 --> LR
    SU -->|ProfileRpc| PB
    MH -->|ProfileRpc| PB
    SH -->|ProfileRpc| PB
    PB --> REG
    PB --> UMS
    PH --> UMS
    PH --> REG
    PH --> DH
    DH --> U4
    LR --> U4
    CLI --> REG
    CLI --> UMS
```

1. 系统「应用双开」页面 / `bin/miapp` 发起创建 → `ProfileControl` 向 `UserManagerService` 请求保留 ID（`pending.*` 写入 `clones.properties`）。
2. `ProfileHook` 在 `createUserInternalUnchecked` 里校验 `pending.*` 并给 flags 打上 `0x800000`，`checkAndGetXSpaceUserId` 返回目标 ID。
3. `UserManagerService` 创建真正的 `CLONE` profile（999 / 998…991），随后 `installExistingPackageAsUser` 安装应用并 `startProfile` 启动。
4. 桌面 / 设置 / 安全核心进程的 `ClientHook` / `DisplayHooks` 把分身标签改为「应用 2…10」，`LauncherRename` 处理改名广播。
5. 启动分身应用时 `XSpaceManagerServiceImpl` 的 `checkXSpaceControl` / `resolveXSpaceIntent` 被 Hook，弹出分身选择器并带上目标用户。
6. 澎湃 OS 3/4 另有 `prepare-system` 提取 ROM 的 `libhyper_os_*` 并挂载转发库（`security_badge` / `dart_badge` / `runtime_titles`）；旧 ROM 无这些库时跳过。

### 创建分身流程

```mermaid
flowchart LR
    A["「应用双开」点击创建"] --> B["SecurityUi / ProfileRpc<br/>add 请求"]
    B --> C["ProfileControl.create<br/>create-user --user-type CLONE"]
    C --> D["ProfileHook · createUserInternalUnchecked<br/>校验 pending.* → 放行保留 ID"]
    D --> E["UserManagerService<br/>创建 CLONE profile 998"]
    E --> F["installExistingPackageAsUser<br/>安装应用到该用户"]
    F --> G["ProfileStartup.boot<br/>startProfile → isUserUnlocked"]
    G --> H["桌面 / 选择器出现「应用 3」"]
```

<a id="compat"></a>
## 📱 兼容性

| 系统 | SDK | 静态检查（`ci/check_ota_matrix.py`） |
| :--- | :---: | :--- |
| 澎湃 OS 3.0 / 4.0（HyperOS 3/4） | 36 / 37 | 完整支持（上游 + 9 分身定制原有） |
| 澎湃 OS 2（HyperOS 2） | 35 | 12/13 PASS（`native` N/A：无 libhyper_os_* 原生库） |
| 澎湃 OS 1（HyperOS 1） | 34 | 12/13 PASS（`native` N/A） |
| MIUI 14（fuxi · 小米 13 V14.0.32.0） | 33 | 12/13 PASS（`native` N/A） |
| MIUI 14（star · 小米 11 Ultra V14.0.11.0） | 33 | 12/13 PASS（`native` N/A） |
| HyperOS 1（cmi · 小米 10 Pro OS1.0.9.0.TJACNXM） | 33 | 12/13 PASS（`native` N/A） |

> 全部结论来自仓库自带的 ROM 静态检查，未在真机逐项验证；详见 [docs/适配改造-记录.md](docs/适配改造-记录.md) 与 [docs/兼容性实测-MIUI14-HyperOS1-2.md](docs/兼容性实测-MIUI14-HyperOS1-2.md)。

<a id="install"></a>
## 📥 安装

1. 下载 [Releases](../../releases) 里的 `MiAppXSpace-<版本>.zip`（或按下面「本地构建」自行生成 `dist/MiAppXSpace-<版本>.zip`）；
2. 在 KernelSU / Magisk 管理器中刷入；
3. 在 LSPosed 启用 `io.github.isxlan0.miappxspace`，作用域勾选：**系统框架、系统桌面、安全核心组件、手机管家、系统界面、设置**；
4. 重启后在系统「应用设置 → 应用双开」里创建和管理分身。

要求：arm64-v8a、Android 13–17（SDK 33–37）、支持 libxposed API 102 的 LSPosed、Magisk 或 KernelSU。

> ⚠️ 覆盖安装注意：不同构建的签名证书可能不同（本仓库自构建使用 `.local/signing.p12` 自动生成的本地证书），签名不一致时先卸载旧 `bridge.apk` 再刷入。

<a id="structure"></a>
## 📦 仓库结构

```
miappxspace-magisk/
├── module/                  ← Magisk / KernelSU 模块树（zip 内容 = 此目录）
│   ├── module.prop / customize.sh / post-fs-data.sh / service.sh / …
│   └── bin/miapp            ← 命令行入口（ProfileControl）
├── src/                     ← 源码
│   ├── main/java/…          ← Java：system_server / 桌面 / 安全核心 / 手机管家 / 设置 Hook
│   ├── main/assets/         ← 指纹规则（java-patterns.properties、management-patterns.properties）
│   ├── main/resources/      ← libxposed 模块元数据（module.prop、scope.list、java_init.list）
│   └── native/              ← C++：系统库转发（prepare-system、security_badge、dart_badge、runtime_titles）
├── ci/                      ← 静态检查与回归（check_ota_matrix、OtaCompatibility、OtaHookContracts、verify_package …）
├── docs/                    ← 兼容性实测、改造记录、OTA 列表样例
├── build.py / build_native.py / prepare_dependencies.py / release_metadata.py
├── extract_ota_file.py      ← 从完整卡刷包按需提取 ROM 文件（HTTP Range，不刷机）
├── CHANGELOG.md / LICENSE
└── .github/workflows/ci.yml ← 单元测试
```

<a id="build"></a>
## 🛠 本地构建与验证

依赖：Python 3、JDK 21、Android SDK（build-tools 36.0.0 / platform android-36）、NDK r27d。

```sh
export ANDROID_HOME=/path/to/android-sdk NDK_HOME=/path/to/ndk JAVA_HOME=/path/to/jdk-21
python3 prepare_dependencies.py   # 下载并校验 libxposed API 102 AAR（SHA-256 固定）
python3 build.py                  # → dist/MiAppXSpace-<版本>.zip + dist/bridge.apk
python3 ci/verify_package.py      # 校验包结构 / 版本 / 签名证书
python3 -m unittest discover -s ci -p 'test_*.py' -v
```

## 🔬 ROM 兼容性检查

```sh
# 1) 从完整卡刷包按需提取目标文件（需要 dump.erofs 1.8.3+，支持 --cat）
python3 ci/audit_ota_matrix.py --list docs/ota-list-hyperos2.txt --output build/ota-hyperos2 \
  --dump-erofs /path/to/dump.erofs --workers 1 --max-download-mib 1024
# 2) 用生产同款识别规则跑静态兼容检查
python3 ci/check_ota_matrix.py --fixtures build/ota-hyperos2 --workers 1
```

列表文件每行 `<label> <完整卡刷包 URL>`；无 `libhyper_os_*` 原生库的旧 ROM，`native` 检查记 N/A（纯 Java Hook 模式）。

<a id="limits"></a>
## ⚠️ 已知限制

- 旧 ROM 无 `libhyper_os_*` 原生库 → 桌面徽标 / 标题的 native 补丁不可用（`native` 检查 N/A），只有 Java 层标签 Hook；
- MIUI 14 无 `BroadcastReceiver.getSentFromUid` → 改名广播通道不可用（只剩 system_server 写 TSV 的通道）；
- MIUI 14 的确认删除监听器没有 `reset.kind` 字段 → 模块的「一次删全部分身」增强不生效（原版删除流程照走）；
- MIUI 14 的 `dialog.icon` 只有 `setIconAttribute(int)` → 选择器对话框不设图标（其余正常）；
- 所有结论来自 ROM 静态检查，未在真机逐项验证。

<a id="tests"></a>
## 🧪 测试与验证基线

| 验证项 | 命令 | 结果 |
| :--- | :--- | :--- |
| 单元测试 | `python3 -m unittest discover -s ci -p 'test_*.py'` | 37 tests OK（1 skipped） |
| 包完整性 / 版本 / 签名 | `python3 ci/verify_package.py` | PASS（`Package verified`） |
| MIUI 14 静态兼容 | `python3 ci/check_ota_matrix.py --fixtures build/ota-miui14 --workers 1` | 12/13 PASS（`native` N/A），exit 0 |
| 小米 11 Ultra (star) MIUI 14 静态兼容 | `python3 ci/check_ota_matrix.py --fixtures build/ota-miui14-star --workers 1` | 12/13 PASS（`native` N/A），exit 0 |
| 小米 10 Pro (cmi) HyperOS 1 静态兼容 | `python3 ci/check_ota_matrix.py --fixtures build/ota-cmi --workers 1` | 12/13 PASS（`native` N/A），exit 0 |
| HyperOS 1 静态兼容 | `python3 ci/check_ota_matrix.py --fixtures build/ota-hyperos1 --workers 1` | 12/13 PASS（`native` N/A），exit 0 |
| HyperOS 2 静态兼容 | `python3 ci/check_ota_matrix.py --fixtures build/ota-hyperos2 --workers 1` | 12/13 PASS（`native` N/A），exit 0 |

> 兼容性检查的数据来自官方完整卡刷包：用 `ci/audit_ota_matrix.py` 按需提取 framework / services / miui-* / SecurityCoreAdd / SecurityCenter / MiuiHome / Settings / build.prop，再用生产同款指纹规则做静态匹配。

## 💬 反馈与贡献

- 问题反馈：提 [Issue](../../issues)（请附机型、系统版本、模块版本、LSPosed 版本、复现步骤）。
- 上游问题：先确认是上游问题还是本定制版问题，再决定去 [上游 Issues](https://github.com/isxlan0/MiAppRepeatedlyPass/issues) 反馈。
- 兼容性适配：新增机型 / 系统版本时，按 [docs/适配改造-记录.md](docs/适配改造-记录.md) 的流程跑 ROM 静态检查并补指纹 profile。

## 📝 更新日志

完整记录见 [CHANGELOG.md](CHANGELOG.md)。最新：

- **v1.3.4**：修复桌面卸载 extra 分身删错 user（Issue #4）；适配小米 10 Pro (cmi) HyperOS 1（Issue #5）
- **v1.3.3**：修复 star MIUI 14 14.0.11 的 CLONE 配额限制（Issue #3）：追加配额兜底 Hook、提升 getMaxSupportedUsers
- **v1.3.2**：修复 star MIUI 14 14.0.11 的 PreferenceCategory 回退（Issue #2）
- **v1.3.1**：适配小米 11 Ultra（star）MIUI 14 14.0.11（Issue #1）；作者/维护者信息改为单走一个6
- **v1.3.0**：补齐旧系统 security / management 指纹（HyperOS 2 / HyperOS 1 / MIUI 14）
- **v1.2.9**：旧系统兼容层（SDK 33–37 门禁、可选 Hook 兼容、无原生库跳过）
- **v1.2.8**：9 分身源码同步 + 997 起闪退修复 + 澎湃 OS 3.0 适配

## 🙏 上游与致谢

- 上游：[isxlan0/MiAppRepeatedlyPass](https://github.com/isxlan0/MiAppRepeatedlyPass)（作者 Xiao Lan，MIT）
- 9 分身定制版：[JACKTPAN/MiAppRepeatedlyPass](https://github.com/JACKTPAN/MiAppRepeatedlyPass)
- [libxposed API](https://github.com/libxposed/api) · [LSPosed](https://github.com/LSPosed/LSPosed) · [KernelSU](https://github.com/tiann/KernelSU) · [Magisk](https://github.com/topjohnwu/Magisk) · [AOSP](https://android.googlesource.com/platform/frameworks/base/)

## 📄 License

MIT，见 [LICENSE](LICENSE)。上游的免责声明与权利归属同样适用；本项目仅供学习交流，刷机与模块使用风险自负。
