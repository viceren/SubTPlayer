# SubTPlayer（AlistMpv NeoPlayer 复刻版）— 项目协作规则

## 仓库与构建规则（重要）

1. **测试只在本地运行，不在 GitHub 上跑测试**
   - 单元测试、单模块测试、Kotlin/Java 编译检查都在本地执行：
     ```bash
     export JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot"
     ./gradlew.bat :app:compileDebugKotlin --offline
     ./gradlew.bat :app:testDebugUnitTest --offline
     ```
2. **只有需要生成 APK 时才推送到 GitHub 编译**
   - 不要每改一点代码就 push；累积好一批可验证的改动、本地 `compileDebugKotlin` 与 `testDebugUnitTest` 通过后再推送。
   - 纯文档（`*.md`）更新**不要单独触发 APK 构建**：workflow 已设为仅 `workflow_dispatch`（手动触发），推送后如需出包再在 GitHub Actions 页面点 **Run workflow** 或用 API dispatch。
3. **标准出包流程**
   1. 本地改代码 → 本地 `:app:compileDebugKotlin` 与 `:app:testDebugUnitTest` 通过
   2. `git commit` 并 `git push origin main`（走系统代理 `http://127.0.0.1:7897`）
   3. 手动触发 `Build Debug APK` workflow（`workflow_dispatch`）
   4. 等 `native-mpv` / `native-openlist`（有缓存时秒过）与 `build-apk` 全绿
   5. 下载 `alistmpv-debug-apk` artifact（大 zip 用 `curl -C -` 断点续传直到 `unzip -t` 通过）
   6. 真机测试：`adb -s AG9L026311005450`；注意 CI debug 签名与本机不同，签名冲突时需先 `adb uninstall com.example.alistmpv` 再 `adb install`（卸载会清应用数据）

## 原生库来源（纯源码编译）

- 仓库**不提交**任何 APK 提取的 `.so`（`app/src/main/jniLibs/` 已在 `.gitignore`）。
- `native-mpv`：从 `mpv-android@2353421` 源码编译（mbedtls 需补丁 `scripts/mbedtls.sh` 加 `CFLAGS="-fPIC -O2"`），`MPVLib.kt` / `MPVView.kt` 已对齐上游 JNI（无 `getPropertyNode`/`commandNode`，回调为 `event(int)`，`trackList()` 用 `track-list/N/...` 读取）。
- `native-openlist`：从 `OpenList v4.2.9` + `OpenList-Mobile` 的 `openlistlib` gomobile 绑定编译（需 `go get -tool golang.org/x/mobile/cmd/gobind` 与 `go get golang.org/x/mobile/bind`）。
- FRC（`libmpvex_frc.so`）无公开源码，CI 构建不含它；`FrcNativeBridge.isAvailable` 为 false 时界面已做降级提示。
- CI 内 `settings.gradle.kts` 被替换为官方 `google()` / `mavenCentral()`（本地仓库里配置的国内镜像在 GitHub runner 上常超时）。

## 本地调试环境

- SDK：`D:\build-env\android-sdk`（`local.properties` 已指向）
- JDK：`C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot`（Python `python3` 是 Store 占位程序，别用）
- 真机：HONOR PNM-AN20，serial `AG9L026311005450`，2172×2352 / 480dpi；原版包名 `live.alist.mpv.gp`（NeoPlayer），复刻包名 `com.example.alistmpv`
- WebDAV 测试服：`node D:\A - neo\apk\webdav-test-server.js`（实际监听 **8080**，账号 `alist/alist123`），配合 `adb reverse tcp:8080 tcp:8080`
- 注意：真机中文 IME（讯飞/搜狗）会把 `adb shell input text` 打成中文乱码，避免用 input text 填表；荣耀底部任务栏遮挡 y≈2200 以下区域

## 约束

- 不复用原版第三方凭据（dandanplay appId/appSecret 默认空，由用户自填 DataStore 或 `-PdandanplayAppId` 注入），不使用原版品牌 logo / 图标 / 签名证书，不接 PRO Billing、Pairip、广告 SDK。
- 修改 `C:\Users\Administrator\.claude\settings.json` 属自我修改，须由用户自己在 `!` 中执行。
