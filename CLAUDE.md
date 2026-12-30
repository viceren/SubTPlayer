# SubTPlayer（AlistMpv NeoPlayer 复刻版）— 项目协作规则

## 仓库与构建规则（重要）

1. **单元测试与单模块测试在本地编译运行，不在 GitHub Actions 上跑测试**
   - 单元测试、单模块/单测类测试、Kotlin/Java 编译检查都在本地执行（PowerShell）：
     ```powershell
     $env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-17.0.21.10002-hotspot'
     .\gradlew.bat :app:compileDebugKotlin --offline
     .\gradlew.bat :app:testDebugUnitTest --offline
     # 只跑指定测试类 / 模块范围
     .\gradlew.bat :app:testDebugUnitTest --tests "com.example.alistmpv.NeoMetricsTest" --offline
     ```
   - 本地出包验证时必须带 CI 原生库 init 脚本，否则默认打进仓库内旧版 `jniLibs/libmpv.so`，与 `MPVLib` JNI 不匹配：
     ```powershell
     $gradle = 'C:\Users\Administrator\.gradle\wrapper\dists\gradle-9.6.0-bin\42k10rwplmzkhuboz9kdazi7s\gradle-9.6.0\bin\gradle.bat'
     & $gradle :app:testDebugUnitTest :app:assembleDebug --offline -I 'D:\A - neo\apk\ci-jnilibs.init.gradle'
     ```
2. **变更可直接推送，出包须用户明确指示**
   - 远程 `origin` 已指向 `https://github.com/viceren/SubTPlayer.git`，主分支为 `main`，仓库本地 git 代理已配置为 `http://127.0.0.1:7897`。
   - 代码等变更在本地编译、单元测试 / 单模块测试通过后，**可直接 `git commit` 并 `git push origin main` 到该仓库，无需逐次征求确认**。
   - **出包（触发 `Build Debug APK` / `workflow_dispatch`）必须等用户明确指示**，不得自行 dispatch 触发 CI 构建。
   - 保持 `build.yml` 仅监听 `workflow_dispatch`，使 push 变更不会自动触发打包。
   - 纯文档（`*.md`）更新不要单独触发 APK 构建。
3. **标准变更推送与出包流程**
   1. 本地改代码 → 本地 `:app:compileDebugKotlin` 与 `:app:testDebugUnitTest`（或对应单模块测试）通过
   2. `git commit` 并 `git push origin main` 到 `https://github.com/viceren/SubTPlayer`（可直接执行，push 不会自动出包）
   3. **仅在用户明确要求出包后**，才触发 `Build Debug APK` workflow：在 GitHub Actions 页面点 **Run workflow**（选 `main`），或用 API dispatch：
      `POST https://api.github.com/repos/viceren/SubTPlayer/actions/workflows/build.yml/dispatches`，body `{"ref":"main"}`（需带 PAT 鉴权）。
   4. 等 `native-mpv` / `native-openlist`（有缓存时秒过）与 `build-apk` 全绿（CI 只编译打包，测试已在本地完成）
   5. 下载 `alistmpv-debug-apk` artifact（大 zip 用 `curl -C -` 断点续传直到 `unzip -t` 通过）
   6. 真机测试：`adb -s AG9L026311005450`；注意 CI debug 签名与本机不同，签名冲突时需先 `adb uninstall com.example.alistmpv` 再 `adb install`（卸载会清应用数据）
4. **自主推进原则**
   - 除非确实需要用户确认（例如：出包 `workflow_dispatch`、不可逆/破坏性操作、需要外部账号/凭据/付费/人工桌面操作等），默认自主完成代码实现、本地编译与单测、真机验证、文档更新、commit 与 push，不要中途停下来等待确认。
   - 每轮结束统一汇报已完成项、验证结果与剩余待办/外部依赖。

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
