<div align="center">

# 🧩 MiApp XSpace · 9 分身模块

**小米 / 澎湃 OS 系统级应用多开（libxposed API 102）· 最多 9 个分身 · 自定义分身名 · SDK 33–37**

<img src="https://img.shields.io/badge/Android-13%20%E2%80%93%2017%20(SDK%2033%E2%80%9337)-3DDC84?style=for-the-badge&logo=android&logoColor=white" />
<img src="https://img.shields.io/badge/libxposed-API%20102-7C4DFF?style=for-the-badge" />
<img src="https://img.shields.io/badge/Root-Magisk%20%7C%20KernelSU-00AF9A?style=for-the-badge" />
<img src="https://img.shields.io/badge/Arch-arm64--v8a-FF6F00?style=for-the-badge" />
<img src="https://img.shields.io/badge/License-MIT-F472B6?style=for-the-badge" />
<img src="https://img.shields.io/badge/Based%20on-isxlan0%2FMiAppRepeatedlyPass-2088FF?style=for-the-badge&logo=github" />

[📱 兼容性](#-兼容性) · [📥 安装](#-安装) · [🗂 仓库结构](#-仓库结构) · [🛠 本地构建与验证](#-本地构建与验证) · [🔬 ROM 兼容性检查](#-rom-兼容性检查) · [⚠️ 已知限制](#️-已知限制)

</div>

---

## ✨ 这是什么

把小米 / 澎湃 OS 自带的「应用双开」从 1 个分身（user 999）扩到 **9 个**（999 + 998…991，连主应用共 10 份）：

- 基于 Android 原生 `CLONE` profile（`android.os.usertype.profile.CLONE`），保留原包名和签名，各分身独立用户空间与数据；
- Xposed（libxposed API 102）Hook `system_server` / 系统桌面 / 安全核心组件 / 手机管家 / 设置 / SystemUI；
- 通过系统「应用双开」页面创建和管理，支持**自定义分身名称**；
- 基于上游 [isxlan0/MiAppRepeatedlyPass](https://github.com/isxlan0/MiAppRepeatedlyPass)（作者 Xiao Lan）的 9 分身定制版，本仓库在其之上补齐了旧系统（MIUI 14 / 澎湃 OS 1 / 2）的兼容适配。

## 📱 兼容性

| 系统 | SDK | 静态检查（`ci/check_ota_matrix.py`） |
| :--- | :---: | :--- |
| 澎湃 OS 3.0 / 4.0（HyperOS 3/4） | 36 / 37 | 完整支持（上游 + 9 分身定制原有） |
| 澎湃 OS 2（HyperOS 2） | 35 | 12/13 PASS（`native` N/A：无 libhyper_os_* 原生库） |
| 澎湃 OS 1（HyperOS 1） | 34 | 12/13 PASS（`native` N/A） |
| MIUI 14 | 33 | 12/13 PASS（`native` N/A） |

> 全部结论来自仓库自带的 ROM 静态检查，未在真机逐项验证；详见 [docs/适配改造-记录.md](docs/适配改造-记录.md) 与 [docs/兼容性实测-MIUI14-HyperOS1-2.md](docs/兼容性实测-MIUI14-HyperOS1-2.md)。

## 📥 安装

1. 下载 [Releases](../../releases) 里的 `MiAppXSpace-<版本>.zip`（或按下面「本地构建」自行生成 `dist/MiAppXSpace-<版本>.zip`）；
2. 在 KernelSU / Magisk 管理器中刷入；
3. 在 LSPosed 启用 `io.github.isxlan0.miappxspace`，作用域勾选：**系统框架、系统桌面、安全核心组件、手机管家、系统界面、设置**；
4. 重启后在系统「应用设置 → 应用双开」里创建和管理分身。

要求：arm64-v8a、Android 13–17（SDK 33–37）、支持 libxposed API 102 的 LSPosed、Magisk 或 KernelSU。

> ⚠️ 覆盖安装注意：不同构建的签名证书可能不同（本仓库自构建使用 `.local/signing.p12` 自动生成的本地证书），签名不一致时先卸载旧 `bridge.apk` 再刷入。

## 🗂 仓库结构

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
├── docs/                    ← 兼容性实测与改造记录
├── build.py / build_native.py / prepare_dependencies.py / release_metadata.py
├── extract_ota_file.py      ← 从完整卡刷包按需提取 ROM 文件（HTTP Range，不刷机）
├── CHANGELOG.md / LICENSE
└── .github/workflows/ci.yml ← 单元测试
```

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
python3 ci/audit_ota_matrix.py --list build/ota-list-hyperos2.txt --output build/ota-hyperos2 \
  --dump-erofs /path/to/dump.erofs --workers 1 --max-download-mib 1024
# 2) 用生产同款识别规则跑静态兼容检查
python3 ci/check_ota_matrix.py --fixtures build/ota-hyperos2 --workers 1
```

列表文件每行 `<label> <完整卡刷包 URL>`；无 `libhyper_os_*` 原生库的旧 ROM，`native` 检查记 N/A（纯 Java Hook 模式）。

## ⚠️ 已知限制

- 旧 ROM 无 `libhyper_os_*` 原生库 → 桌面徽标 / 标题的 native 补丁不可用（`native` 检查 N/A），只有 Java 层标签 Hook；
- MIUI 14 无 `BroadcastReceiver.getSentFromUid` → 改名广播通道不可用（只剩 system_server 写 TSV 的通道）；
- MIUI 14 的确认删除监听器没有 `reset.kind` 字段 → 模块的「一次删全部分身」增强不生效（原版删除流程照走）；
- MIUI 14 的 `dialog.icon` 只有 `setIconAttribute(int)` → 选择器对话框不设图标（其余正常）；
- 所有结论来自 ROM 静态检查，未在真机逐项验证。

## 🙏 上游与致谢

- 上游：[isxlan0/MiAppRepeatedlyPass](https://github.com/isxlan0/MiAppRepeatedlyPass)（作者 Xiao Lan，MIT）
- 9 分身定制版：[JACKTPAN/MiAppRepeatedlyPass](https://github.com/JACKTPAN/MiAppRepeatedlyPass)
- [libxposed API](https://github.com/libxposed/api) · [LSPosed](https://github.com/LSPosed/LSPosed) · [KernelSU](https://github.com/tiann/KernelSU) · [Magisk](https://github.com/topjohnwu/Magisk) · [AOSP](https://android.googlesource.com/platform/frameworks/base/)

## 📄 License

MIT，见 [LICENSE](LICENSE)。上游的免责声明与权利归属同样适用；本项目仅供学习交流，刷机与模块使用风险自负。
