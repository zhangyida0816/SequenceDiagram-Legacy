# Building 1.5.6.4

Compile against IDEA Community 2024.2.1 using JDK 21 (the oldest maintained SDK). Run the Java regression suite with the temporary 242 test descriptor, and then build the actual 243–263.* distribution with the default release descriptor:

```sh
./gradlew -PcompatSince=242 test
./gradlew buildPlugin
```

The release ZIP is `build/distributions/SequenceDiagram-Legacy-1.5.6.4-Java.zip`. The GitHub Actions matrix uses the exact release artifact from its build job across all target release lines, verifies downloaded official IDE checksums, checks each IDE build number, and fails on unresolved compatibility problems. The previous legacy source is retained at commit `dcfe8e6588f5193947d27932f9e40d58e11f7f7c` for building 1.5.6.3 with experimental Kotlin K1 support.

The following previous instructions apply to the 2024.2 release.

# 构建 Legacy 1.5.6.2

上游仓库 https://github.com/Vanco/SequencePlugin ，选用 v1.3.x 分支提交 f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78 （2021-07-22，Release for 192-193.*）。上游 build.gradle.kts 的项目版本是 1.5.1，SDK 为 2019.2.4。本地修复分支 fix/legacy-1.5.6-overlay，由 fix/legacy-1.5.6-drag 的 d5f592d693cd4532655434faefd4f3d2c1ae6096 派生。未改动远端。旧构建文档保存在 BUILD.upstream.md。

## 从源码构建

在解压后的 Sequence151 目录开 Windows PowerShell，使用 Temurin 21 或兼容的 JDK 21。仅在当前终端设置 JAVA_HOME。使用 Gradle Wrapper 8.10.2、IntelliJ Platform Gradle Plugin 2.2.1、Plugin Verifier 1.384。首次构建需联网下载工具和依赖。Java 源码调用 IDE 捆绑的 Kotlin 插件，项目本身无需 Kotlin 编译器。

```powershell
$env:JAVA_HOME = 'D:\tools\jdk-21'
.\gradlew.bat clean test buildPlugin verifyPlugin
```

本次实测使用已经解压的官方 IntelliJ IDEA Community 2024.2.1 SDK（含 lib/testFramework.jar，build.txt 为 IC-242.21829.142）和已缓存依赖，以便固定目标版本。

```powershell
$idea = 'D:\tools\ideaIC-2024.2.1'
.\gradlew.bat "-PideaHome=$idea" --offline --no-daemon clean test buildPlugin verifyPlugin --continue
```

产物位于 build/distributions，JUnit 和验证报告分别在 build/reports/tests 和 build/reports/pluginVerifier。构建不依赖业务工程。不要使用 clean 清理正在运行的开发沙箱。

## 复测发行包

在 PowerShell 7 中指定解压目录执行下列命令。测试脚本把 ZIP 解压到新的隔离目录，仅编译测试代码，从成品 JAR 加载插件。JBR 使用 Windows 版 21.0.3+13-b509.11。测试进程把 HTTP/HTTPS 代理设为本机端口 1。

```powershell
.\Test-Zip.ps1 -IdeaHome $idea -JbrHome 'D:\tools\jbr' -GradleHome 'D:\tools\gradle-8.10.2'
```

默认执行 250 项，包含使用插件自身面板与两根滚动条的鼠标越界拖动测试。命令末尾追加 -Stress 可额外执行 validation 里的三项测试，检查取消写入、超大 PNG 导出和重复读取字段的分析成本。字段计时写入 build/field-cost.csv。

## 在 JDK 8 上验证业务样例

仅测试者需要本地 JDK 8。使用 PowerShell 7，命令只为本次调用指定工具目录。

```powershell
.\Test-Java8.ps1 -Jdk8 'D:\tools\jdk8'
```

脚本在 build 下新建随机目录，对 validation/dispatch 各例的临时副本加入打印语句。实际用 javac 1.8 编译、运行，逐行核对 runtime8.txt。Gradle 和 ZIP 测试用未插桩的源文件做 PSI 分析，比较叶方法及其顺序，并核对 SDT 重载和 PlantUML 输出。原始 54 例来自 1.5.5 复审，新 24 例的目录以 Extra 开头。

另有五个独立样例，入口为 demo.Example、demo.DelegationDemo、demo.DispatchDemo、demo.StabilityDemo 和 demo.ReleaseDemo。可用 runIde 启动隔离测试工程，导入 sample-java8，设 src 为源码根。指定独立的沙箱目录以免覆盖其他测试。

```powershell
$box = Join-Path (Get-Location) '.sdk\manual-test'
$demo = (Resolve-Path 'sample-java8').Path
.\gradlew.bat --offline "-PideaHome=$idea" "-PsandboxDir=$box" "-PdemoPath=$demo" runIde
```

runIde 默认会将本次构建的插件写入沙箱。若要专门验证指定的成品 ZIP，可先将其解压至独立沙箱的 IC-2024.2.1/plugins 目录，并在 runIde 命令加上 -x prepareSandbox。请勿对日常使用的 IDE 配置目录运行上述命令。

安装包中只含插件 JAR。SDK、构建工具、示例和测试工具不随插件安装。构建已固定归档排序和时间戳。跨系统、换行符、JDK 或依赖不同仍可能使哈希变化。
