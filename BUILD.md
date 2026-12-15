# 构建 Legacy 1.5.3

上游仓库 https://github.com/Vanco/SequencePlugin ，选用 v1.3.x 分支提交 f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78 （2021-07-22，Release for 192-193.*）。上游 build.gradle.kts 的项目版本是 1.5.1，SDK 为 2019.2.4。本地修复分支 legacy/idea-242-1.5.3，由 legacy/idea-242-1.5.2 的 51a74079051e8096d649a19b237bf1d17372cb4a 派生。未改动远端。旧构建文档保存在 BUILD.upstream.md。

## 从源码构建

在解压后的 Sequence151 目录开 Windows PowerShell，使用 Temurin 21 或兼容的 JDK 21。仅在当前终端设置 JAVA_HOME。使用 Gradle Wrapper 8.10.2、IntelliJ Platform Gradle Plugin 2.2.1、Plugin Verifier 1.384。首次构建需联网下载工具和依赖。Java 源码调用 IDE 捆绑的 Kotlin 插件，项目本身无需 Kotlin 编译器。

```powershell
$env:JAVA_HOME = 'D:\tools\jdk-21'
.\gradlew.bat clean test buildPlugin verifyPlugin
```

本次实测使用已经解压的官方 IntelliJ IDEA Community 2024.2.1 SDK（含 lib/testFramework.jar，build.txt 为 IC-242.21829.142）和已缓存依赖，以便固定目标版本。

```powershell
$idea = 'D:\tools\ideaIC-2024.2.1'
.\gradlew.bat "-PideaHome=$idea" --offline clean test buildPlugin verifyPlugin --continue
```

产物位于 build/distributions，JUnit 和验证报告分别在 build/reports/tests 和 build/reports/pluginVerifier。构建不依赖业务工程。不要使用 clean 清理正在运行的开发沙箱。

## 复测发行包

在 PowerShell 7 中指定解压目录执行下列命令。测试脚本把 ZIP 解压到新的隔离目录，仅编译测试代码，从成品 JAR 加载插件。JBR 使用 Windows 版 21.0.3+13-b509.11。测试进程把 HTTP/HTTPS 代理设为本机端口 1。

```powershell
.\Test-Zip.ps1 -IdeaHome $idea -JbrHome 'D:\tools\jbr' -GradleHome 'D:\tools\gradle-8.10.2'
```

默认执行 60 项。命令末尾追加 -Stress 可额外执行 validation/StressTest.java 的两项测试，检查取消写入与超大 PNG 导出。

手动测试可用 runIde 启动独立沙箱，导入 sample-java8 并设置 src 为源码根目录。样例不依赖构建工具，使用 JDK 8 的 javac 编译，入口 demo.Example 和 demo.DelegationDemo。
