# Legacy 1.5.1 编译及兼容性测试

2026-12-15，Windows 11，目标 IntelliJ IDEA Community 2024.2.1，Build IC-242.21829.142。完整上游克隆中的 origin/v1.3.x 对应 f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78，构建脚本确认 1.5.1。独立本地兼容分支 legacy/idea-242。未修改已有商业插件或用户 IDEA 配置。

## 发行包

SequenceDiagram-Legacy-1.5.1-IDEA2024.2.zip，244773 字节。SHA-256 为 0668c8a59931a4c1e7de7c029868ae9cb22fac057a7b10703c6fe785497518d2。ZIP 和唯一的插件 JAR 通过 CRC 校验，含 151 个 class，SequencePanel 字节码版本 65。已核实描述文件 local.sequence.legacy151、1.5.1、242 至 242.* 和三项许可/署名文件。沙箱 JAR 与 ZIP 内文件逐字节相同。

构建使用进程级 Temurin 21.0.12、Gradle 8.10.2、IntelliJ Platform Gradle Plugin 2.2.1。先执行 clean test buildPlugin verifyPlugin，再更新快捷键和欢迎页并执行 test buildPlugin verifyPlugin，最后修复 UI 线程问题后执行 buildPlugin test verifyPlugin --continue。使用本地官方 SDK 和 --offline。命令见 BUILD.md。原版编译遇到 Markdown API 变更，首轮 Verifier 提示旧重载废弃，已改用 TagRenderer。Swing 表单执行 instrumentCode。

## 测试覆盖

| 场景 | 检查内容 |
| --- | --- |
| Java 8 | 系统已有 Corretto 1.8.0_514 的 javac 和 java 编译运行 sample-java8，输出 Java 8 OK。IDEA Java PSI 测试使用 JAVA_8 描述符。 |
| 普通深链 | step0 到 step12，参数 1、5、10 分别到 step1、step5、step10。 |
| 接口深链 | deep 串联九个单实现接口。深度 1、5、10 分别产生 2、10、20 个方法节点（含入口）。10 层达到 Impl9 → Worker.leaf。实测输出见 evidence/sample-output/deep-10.puml 与 deep.png。 |
| 多实现 | Smart interface 开启时局部变量初始化定位 Blue，另测显式指定 Blue。不能由此推断框架注入场景一定能判断实现类。 |
| Lambda 与循环 | 检查 lambda 内部调用可见，直接及双方法递归能终止。 |
| 同级调用 | 同一方法内连续 600 次调用，含入口共 601 节点。最终 Gradle 测试生成及文本计数 1148 ms。非 GUI 渲染耗时。 |
| 导航、设置和导出 | 检查 PSI 调用点偏移，动作注册、欢迎页、设置表单创建与重置。生成并保存 .sdt、重新载入、绘制 PNG 后用 ImageIO 回读。按旧版文件格式验证结尾换行。检查 PlantUML 文本并输出示例，未调用外部渲染工具。 |


## 最终结果

- Gradle BUILD SUCCESSFUL。8 项测试通过，无跳过。Plugin Verifier 1.384 对 IC-242.21829.142 的最终结论为 **Compatible**，未报告废弃 API。增量 instrumentCode 提示未找到本轮未改动的绑定类，已直接检查成品中 SequenceSettingsComponent.class 含 $$$setupUI$$$，并在 ZIP 测试中创建和重置了表单。
- 在网络受限沙箱使用 Test-Zip.ps1 和 JetBrains Runtime 对最终 ZIP 重跑，8 项通过，耗时 29.313 秒。同级调用 601 节点生成与文本计数 2257 ms。测试仅对该进程配置不可用的 HTTP/HTTPS 代理，未物理断网。插件无授权或云端分析依赖。
- 通过 runIde -x prepareSandbox 在隔离测试环境加载手动解压的 ZIP，未操作用户的插件安装目录或安装向导。JBR 21.0.3，IDEA 2024.2.1，与 Community 1.0.0 同时加载，未发生重复注册。GUI 使用先前独立的 SequenceJava8 工程（Corretto 1.8、语言级别 JDK_1_8），其 Example.java 与单元测试样例不同。
- 首轮 GUI 发现 Alt+Shift+S 被 Save Context 占用，改为 Ctrl+Alt+Shift+Q。后续发现索引查询在界面线程触发 SlowOperations，已将生成、实现查找和导航解析移至后台读操作。最终包在窗口内用新快捷键生成 Example.nested，显示 Outer、Bridge、Port、Only、Worker，双击 Bridge 执行条跳到第 63 行 enter 方法。打开扳手设置，确认默认 5，改为 10，从 step0 重新生成，最大化后可见 step10。正常退出，确认独立 XML 已记录 10。最终运行无该插件的 SlowOperations 或加载错误。

## 边界和环境提示

- 复用的隔离沙箱启动时有内置 com.intellij.gradle 的 GradleJvmSupportMatrix 异常（IllegalArgumentException: 25），在本次安装前已有。另有 Kotlin 注册表键重复、java.awt.Color 序列化警告，未逐项测自定义配色持久化。未修改内置插件。IDE 自身仍可能检查更新。
- 实测仅覆盖上述 Community 构建，未测试 Ultimate、Marketplace 商业版共存、Kotlin 或 K2，未逐项操作所有导出对话框、鸟瞰和右键菜单。Kotlin 插件须启用并使用 K1。未接触用户业务代码或与其 2019 环境逐节点对照。源码和样例未发现统一节点总量限制，超大图仍受内存、索引、项目依赖、过滤及旧版静态解析能力影响。
