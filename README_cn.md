# GrimFox 3.2.4 · Soft Glow — 独立构建

用于 Root/ADB 环境的 Android 原生应用：应用权限管理、模块管理与终端。
这是可构建的应用项目，不是模型界面，也不是用 WebView 拼出来的界面。

## 技术标识

- 版本：**3.2.4**，versionCode **32400**。
- 包名：**`com.grimfox.manager`**。
- 最低 Android 8 / API 26；compile/target SDK 37。
- Java 21，Gradle Wrapper 8.13，Build Tools 36.0.0，NDK r29 `29.0.14206865`。
- `api/` 目录以本地源码形式完整附带，不是需要另外拉取的子模块。

## 构建

```bash
cp local.properties.example local.properties   # 填入 sdk.dir
./gradlew :manager:assembleDebug -I gradle/low-memory.gradle --no-daemon
./tools/build-release.sh                       # 发布版（R8 + 资源压缩）
./tools/check.sh                               # 独立性审计 + 单元测试 + 截图对比
```

Native 组件（4 个二进制 × 4 个 ABI）由 source 重建：

```bash
python3 tools/rebuild-native.py --ndk /path/to/android-ndk-r29
```

`libgrimsh_host.so` 与 `libadb.so` 通过 `RegisterNatives` 按类名注册原生方法，
因此每次 Kotlin 包名变化后都必须重新构建，否则原生方法无法绑定。

## 发布密钥

发布密钥的指纹见 `RELEASE-CERTIFICATE-SHA256.txt`。
私钥不包含在源码压缩包内，请使用单独的 PRIVATE 备份。
Android 不允许用不同签名覆盖安装。

## 版本与更新源

版本与更新仓库统一写在 `grimfox.properties`。`update.githubRepo` 为空时，
应用不会发起任何更新请求，也不会回退到别的仓库。
