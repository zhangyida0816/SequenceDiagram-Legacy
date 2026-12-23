# SequenceDiagram Legacy 1.5.6 验证报告

2026-12-16 · Windows 11 x64 · IntelliJ IDEA Community 2024.2.1 · IC-242.21829.142

**放行范围**　建议将 1.5.6 用作上述环境的 Java 8 稳定版。1.5.5 复审列出的四类错误分派均已修正。实际项目中遇到接口歧义、反射、依赖注入、条件分支或动态代理，仍需结合源码确认。安装后请回到入口方法重新生成，历史文件保留保存时的内容。

## 版本和安装包

- 本次延续用户选定的 [Vanco/SequencePlugin 1.5.1](https://github.com/Vanco/SequencePlugin/tree/f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78)，源分支 v1.3.x，提交 `f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78`，Apache License 2.0。1.5.5 基线为 `1782319f7a4b445e050d2acd11f1ec15c10dd221`，本地分支 `legacy/idea-242-1.5.6`。
- 安装包 `SequenceDiagram-Legacy-1.5.6-IDEA2024.2.zip`，SHA-256 为 `7aa06edab591dcc9e1278affe60e6175991e139ea28c9da787eafdddbfdc9b70`。唯一的插件 JAR 内含 165 个 Java 21 类、原作者声明、Apache 2.0 全文与修改说明。安装包中没有 SDK、JDK、测试代码或额外下载器。
- 插件 ID 为 `local.sequence.legacy151`，兼容声明为 `242` 至 `242.*`。Java 与 Kotlin K1 插件需要启用。保留深度 1–10、默认 5、默认关闭 Smart interface、原有排除规则及本地设置。测试使用 IDE 自带 JBR 21.0.3+13-b509.11，业务工程使用 Corretto 8。

## 复审问题与结果

|问题|关键验收结果|
|---|---|
|P1 调用后仍使用旧对象|SelfMutatingPort 和 SelfMutatingOwner 的连续调用按 redLeaf → blueLeaf 展开。对经别名、数组、闭包或未知调用发生的写入，避免将过期状态当作已知值。|
|P1 工厂方法引用丢失返回类型|FactoryReference、嵌套工厂和工厂回调得到正确的实际接收者。能识别 Child 的场景到达 childLeaf。|
|P1 未知对象误选父类|ArrayRead、Varargs、LocalReassign、ParameterReassign 及捕获的字段通过对照。不能确定下标等情况保守处理。|
|P1 匿名类构造期间虚调用偏向父类|AnonymousHook 到达 childLeaf。补测具名子类、匿名对象、外层实例和父类初始化。|
|泛型、初始化、分派与过滤|GenericIdentity 继续进入子类。显式与隐式父类初始化的顺序一致。Box::new 到达 initLeaf，重写的业务 getter 保留。嵌套同类型包装按调用上下文区分。|
|存盘、重载与导航|SDT 重载重建调用树，恢复 PlantUML 和可解析的 Java 跳转。多义调用位置回退到声明。取消、写入失败、损坏、空文件、多根和异常嵌套等场景检查原图或已有文件的保护。|
|IDE 对话框与生命周期|开发中用 Swing 保存对话框粘贴路径时出现过线程上下文异常。工具窗口已改用 IDEA 文件、消息及配色对话框。延迟动作使用智能指针和项目有效性检查。|
|实验性 Kotlin K1|未使用的局部声明、显式参数与默认值、同名局部函数、重载、递归、构造、私有、包及类过滤有回归测试。保留实时调用和声明位置。K2 未支持。|

## Java 8 实测及深度边界

用 Corretto 1.8.0_514 编译执行 78 个独立样例的插桩副本，核对末端方法名及顺序。用原始无插桩源文件生成时序图，再检查布局、保存重载和 PlantUML 一致性。另执行 sample-java8 中的五个入口。四种配置共 312 次检查。表中一致数仅比较末端方法和顺序，不能据此推算真实工程准确率。

|配置|1.5.5 原 54 例|1.5.6 原 54 例|1.5.6 新增 24 例|1.5.6 合计|
|---|---:|---:|---:|---:|
|10 层，Smart 开，默认过滤|33/54|54/54|24/24|78/78|
|10 层，Smart 关，默认过滤|未测|54/54|24/24|78/78|
|10 层，Smart 开，只有项目过滤|34/54|54/54|24/24|78/78|
|5 层，Smart 关，默认过滤|25/54|53/54|24/24|77/78|

原样重跑上一轮 ProbeTest 得到 **54 项中 1 项失败**。该测试要求每种深度都能显示运行时全部末端方法。RepeatedType 的 blueLeaf 需 7 层，5 层时 At limit 为 1，Cycles 为 0。另用 testRepeatedTypeAtEveryDepth 逐层核对，1–6 层不显示该方法，7–10 层出现。原审查的 54 × 3 份 SDT、PlantUML、统计和末端轨迹与新测试对应输出一致。原 SurfaceTest 的 12 项独立检查均通过。

普通长链在 1、5、10 层分别显示含入口的 2、6、11 个节点。接口与实现可以分开显示，进入实现不再消耗一层。未设置固定节点总数上限。生成和导入按可用堆空间估算，内存不足会中止操作。SDT 导入另设 256 层嵌套保护。

## 构建、成品和文件验证

|检查|实测结果|
|---|---|
|构建与验证|Temurin 21、Gradle 8.10.2、IntelliJ Platform Gradle Plugin 2.2.1。使用本地目标 SDK，按 BUILD.md 离线执行 clean test buildPlugin verifyPlugin。5 分 55 秒，19 项执行成功。Plugin Verifier 1.384 检查 165 个类，返回 **Compatible**。|
|Gradle 测试|10 个测试类，246 项通过，失败、错误和跳过均为 0。含原有 140 项、DispatchMatrixTest 78 项和 ReleaseReadinessTest 28 项。|
|实际安装包|Test-Zip.ps1 -Stress 解包加载成品 JAR，只另编译测试代码。Windows JBR 21.0.3 通过 249/249 项，用时 117.724 秒。包含上述 246 项与 3 项压力检查，两组不累计。|
|压力与取消|601 节点生成耗时 910 ms。960 次读取同一非 final 字段生成 1,921 个节点，预热后 3 轮中位数 183.25 ms。超大 PNG 缩为 6786 × 3562，原尺寸分为 72 块，逐块解码共 279,862,920 像素。取消写入保护通过。计时只对应本机测试数据。|
|历史兼容|用成品 JAR 对 1.5.3、1.5.4 和 1.5.5 留存的 21、34 和 37 份配对文件进行导入和导出。92/92 份图可打开，重新导出的 PlantUML 均匹配原文。|
|Java 8 示例|ReleaseDemo.entry 末端依次为 red、blue、child、child、child、getter、parent、blue。与业务示例直接运行一致。轻量 PSI 环境报告 8 次未解析，数量与样例中的 StringBuilder.append 调用次数一致。桌面沙箱同一示例的未解析数为 0。|

## Windows 桌面运行

1. 将与交付 ZIP 相同的 JAR 解压到独立的 IC-2024.2.1 沙箱，只加载 Legacy 作为外部插件。执行 runIde -x prepareSandbox，打开单独的 Java 8 工程，等待索引完成。快捷键 Ctrl+Alt+Shift+Q 生成 ReleaseDemo.entry，工具栏 ReGenerate 再次生成，均为 37 节点，接口匹配 6/6，截断、循环、未解析、歧义及未匹配均为 0。选项窗口中深度为 10，已启用项目过滤、简单访问器过滤和 Smart interface。双击第二次 go 定位至第 11 行第 21 列。确认退出，日志记录 IDE SHUTDOWN，runIde 成功，未发现 SEVERE、重复服务、缺类或插件载入错误。
2. 在另一独立沙箱同时加载 Community 1.0.0 和 Legacy 1.5.6。用 Welcome 打开之前保存的图，再保存到中文文件名，两个 8,040 字节的 SDT 完全一致。导出 1,101 × 2,080 PNG 和 PlantUML，文本与回归生成的内容相同。双击历史图中第一次 go 定位到第 10 行第 21 列。文件对话框修改后未再看到此前的线程上下文异常。
3. 两个沙箱实际加载的 Legacy JAR 与安装包内的 JAR 已逐字节核对。没有向日常使用的 IDE 安装插件，没有修改全局 Java 或业务工程。未直接操作日常 IDE 的从磁盘安装向导。

## 异常和验证边界

- 一次完整构建中，Gradle 测试进程连接本机端口被拒绝，在执行用例前失败。使用独立守护进程重跑完整流程通过。日志仍出现本机连接 Unexpected type tag 67。ZIP 测试有 IDE ActionUpdater 对事件线程占用时间的警告，未使断言失败。
- 旧配置双插件沙箱内置 com.intellij.gradle 初始化 GradleJvmSupportMatrix 时报告 IllegalArgumentException 25。之前 1.5.5 的空外部插件目录对照也有同样记录。双插件实例运行期间另有两条 Netty ByteBuf 释放警告，未定位根因。约 3 小时 29 分后 Gradle 记录客户端断开并取消该次 runIde，未将其计作正常退出或长稳测试。仅 Legacy 的新沙箱正常退出，仍有内置 Gradle 兼容数据更新和 BuiltInServer 未知请求的警告。
- 安装包自包含，不依赖在线授权、云分析或额外安装 JDK 21。构建用已有缓存和 --offline，成品测试、桌面沙箱将 JVM 的 HTTP/HTTPS 代理设为本机端口 1。未物理断网，未断言整个 IDE 无网络请求。离线机器应事先启用 IDE 自带的 Java、Kotlin 插件。
- 实际覆盖 Community 2024.2.1 Windows 版，未验证 Ultimate、其他补丁版本、与商业插件共存或用户的真实大型工程。保留 1.5.1 的 SDT、PNG、PlantUML 范围。SVG、JPEG、TIFF、Mermaid 属于其他上游分支。静态图可能包含未执行的回调预览，复杂路径仍可能省略、歧义或耗费较多内存。

[使用说明](README.md) · [可复现命令](BUILD.md) · [版本变化](CHANGELOG.md)
