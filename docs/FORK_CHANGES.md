# 本 fork 的修改说明

## 基线与交付范围

- 上游：[sakurakingfifth-debug/PUIInstaller](https://github.com/sakurakingfifth-debug/PUIInstaller)。
- 同步基线：`1a074c88481d0859cc4f47e89108dc5ab6e731a2`。
- 目标：MIUI / HyperOS 系统安装器，固定包名 `com.miui.packageinstaller`。
- 本次交付为 **未签名的 Release 单 APK**；不提供模块 ZIP，不使用 AOSP testkey 或 debug 签名。
- 保留上游通用核心补丁及项目历史。本目录中保留的 `magisk/` 是历史部署脚本，不表示本次交付模块或已验证其安全性。

## 修改清单

### 1. MIUI / HyperOS 专属选项

在原核心补丁选项下增加独立卡片，三个开关默认关闭：

| 选项 | 处理位置 | 边界 |
| --- | --- | --- |
| 绕过系统应用安装拦截 | `PackageManagerServiceImpl.verifyIsolationViolation(ParsedPackage, InstallSource)` | 只匹配相应厂商类及签名，存在时注册 |
| 允许更新系统应用 | `PackageManagerServiceImpl.canBeUpdate(String)` | 只匹配相应厂商类及签名，存在时注册 |
| 允许更新持久应用 | 安装准备调用期间的 `PackageSetting.isPersistent()` | 用线程局部深度限制到同步安装准备过程，不永久修改应用运行属性；对准备方法做去优化 |

参考 HyperCeiler 的对应处理，适配到本项目 libxposed API。移除原 Nothing 专属的 `NtConfigListServiceImplHook` 及开关、注册残留，不删除通用核心补丁。

### 2. 低 targetSdk 安装标志

`InstallEngine` 将原先误用的 `0x00080000` 改为 `0x01000000`。

这不是仅依据注释命名判断：AOSP Android 16 的 `InstallPackageHelper` 将 `installFlags` 与 `INSTALL_BYPASS_LOW_TARGET_SDK_BLOCK`（`0x01000000`）按位与，并据此决定是否进入抛出 `INSTALL_FAILED_DEPRECATED_SDK_VERSION` 的低 targetSdk 拒绝分支。原值 `0x00080000` 在 `VerifyingSession.isVerificationEnabled()` 中用于请求禁用验证，不控制该 targetSdk 比较。

`PackageInstallerService.createSessionInternal()` 仍可能按调用身份清除低 targetSdk 绕过位。正确位值不等于 ROM 上必然生效；系统包名、priv-app 位置、声明安装权限也不单独构成放行证明。

参考代码：
- [PackageManager.java](https://android.googlesource.com/platform/frameworks/base/+/android16-release/core/java/android/content/pm/PackageManager.java)
- [InstallPackageHelper.java](https://android.googlesource.com/platform/frameworks/base/+/android16-release/services/core/java/com/android/server/pm/InstallPackageHelper.java)
- [PackageInstallerService.java](https://android.googlesource.com/platform/frameworks/base/+/android16-release/services/core/java/com/android/server/pm/PackageInstallerService.java)
- [VerifyingSession.java](https://android.googlesource.com/platform/frameworks/base/+/android16-release/services/core/java/com/android/server/pm/VerifyingSession.java)

### 3. sharedUser 配置生效时机与恢复

- 在安装检查时重新读取开关，保留 digest 与 sharedUser 同时开启的条件。
- 临时策略封装在 `ScopedSharedUserPolicy` 中，保留系统原值，在正常返回和异常时恢复。
- 支持嵌套、串行化受包装路径的并发访问，并检查写入及恢复是否真正发生。
- 不声称允许任意更改已安装应用 UID；JVM 测试不证明 ART 静态 final 字段、内联或包装之外的调用路径行为。

### 4. 配置状态与实际 Hook 证据分离

- 将 `activeInSystem` 改为语义明确的 `systemScopeConfigured`；页面展示作用域配置与“运行状态未验证”，不以连接成功或作用域选中冒充 Hook 生效。
- 服务断开时清理本地配置镜像，避免陈旧状态继续显示。
- 新增 `HookDiagnostics`，统一记录方法注册及首次回调，区分初始化错误、部分注册、零注册、已注册但未调用。
- 安装策略仍可依据配置尝试原始 APK，但不把这种策略命名为签名检查已破解。
- 注册成功、回调发生、条件匹配、安装成功是不同证据层级。

### 5. 安装失败诊断

补充暂存复制失败与系统安装结果原文日志；识别持久应用不可更新错误并提示对应选项。

### 6. 构建与包名

- 固定 applicationId 为 `com.miui.packageinstaller`，同步相关组件别名、既有部署脚本中的包名引用。
- Release 不配置 signingConfig；`tools/build.sh` 改为生成未签名单 APK，不调用签名工具。
- 本地运行请显式设置 `JAVA_HOME` 和 `ANDROID_HOME`，不要照搬脚本内的本机默认路径。

```bash
./gradlew :composeApp:assembleRelease --no-daemon --console=plain
# composeApp/build/outputs/apk/release/composeApp-release-unsigned.apk
```

未签名 APK 不能按普通 Android APK 直接安装。实际部署与签名方案需自行适配；不要据此直接替换关键系统组件。

## 已执行的验证与未验证项

已在本地执行 Release 构建，检查产物包名、未签名状态、ZIP 完整性和 16KB 对齐。编译后的 sharedUser 策略及诊断组件通过 12 组主机测试，包括异常恢复、嵌套、配置切换、400 次并发调用、写入及恢复失败检测；另执行过持久应用作用域主机测试。

这些为本地构建和 JVM 验证，不是 GitHub Actions 或 Android 真机验证。尚未验证目标 HyperOS 的实际 Hook 注册、回调、ART 去优化效果与最终安装结果；不承诺兼容所有版本，不将未验证功能标为已生效。

## 来源与许可说明

- PUIInstaller 原项目及其原有 Core Patch N 来源说明予以保留。
- MIUI / HyperOS 相关处理参考 [HyperCeiler](https://github.com/ReChronoRain/HyperCeiler)，特别是 `AllowUpdateSystemApp`、`DisablePersistent` 及隔离检查处理。
- `PersistentAppUpdateHook.kt` 保留 HyperCeiler / AGPL-3.0 来源头；参考项目的许可文本见 [AGPL-3.0.txt](licenses/AGPL-3.0.txt)。该文件用于保留来源许可，不表示重新授权整个混合来源项目。
