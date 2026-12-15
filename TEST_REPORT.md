# SequenceDiagram Legacy 1.5.3 验证报告

2026-12-15 在 Windows 11 上验证，目标 IntelliJ IDEA Community 2024.2.1，IC-242.21829.142。基于官方 Vanco/SequencePlugin 的 v1.3.x 分支 1.5.1 提交 f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78，保留该提交的 Apache-2.0 许可和作者声明。上一版本为本地提交 51a74079051e8096d649a19b237bf1d17372cb4a。修复分支 legacy/idea-242-1.5.3 的提交及文件清单见发行目录 COMMITS.txt、CHANGED_FILES.txt。

## 交付包和验证环境

- SequenceDiagram-Legacy-1.5.3-IDEA2024.2.zip，SHA-256 为 5F24F0F517877DB84E4B307D01A2C7F614497C6C7BDBC9E94FA9BCFCBBB47F9D。内部 JAR 和外层 ZIP 校验通过，IDE 沙箱加载的 JAR 与发行 ZIP 中的 JAR 逐字节一致。ID local.sequence.legacy151，版本 1.5.3，兼容区间 242 至 242.*。类文件版本 65，含 LICENSE、LICENSE-APACHE-2.0.txt、NOTICE.txt。
- Temurin 21、Gradle 8.10.2 和 IntelliJ Platform Gradle Plugin 2.2.1。指定本机 IC 2024.2.1 SDK，离线执行 clean buildPlugin test verifyPlugin --continue，19 个任务成功，3 分 4 秒。Plugin Verifier 1.384 对目标 IDE 返回 Compatible。
- 常规测试 LegacyTest 8 项、ReviewTest 11 项、RepairTest 8 项、AuditTest 25 项、EdgeTest 8 项，共 60 项全通过。AuditTest 与第二轮独立审查代码仅输出目录不同，原先的 19 个失败断言全部通过。
- 直接从 ZIP 解压的 JAR 加载插件，仅编译测试类，Windows JBR 21.0.3，Java 8 PSI，Test-Zip.ps1 -Stress 共 62/62 通过，用时 42.451 秒。包含前述 60 项和两项扩展测试，不重复相加。HTTP 和 HTTPS 代理仅在测试进程内设为不可用的本机端口。未物理断网或抓包。
- Corretto 1.8.0_514 的 javac 和 java 编译并执行独立样例，输出 Java 8 OK 和 Reached Target.leaf。未改动系统 Java 环境变量和业务项目。

## 第二轮审查逐项复核

| 审查项 | 实测结果 |
| --- | --- |
| A1 接口装饰器 | 2 层 4 个节点，10 层 6 个节点，Cycles 0，匹配 2/2，最终执行 Real.leaf。另对 1 到 10 每层验证节点数不减少。真递归、互调和九段单实现接口链测试通过 |
| A2 字段改写 | 开启 Smart interface，调用方将 h.p 从 Red 改为 Blue 后指向 Blue，分支无法确定时未强选实现 |
| A3 默认方法、父类 | 覆盖默认方法后只出现 Real.leaf。显式 super.go 时先进入 Real.go，再进入 Port.go 和 base |
| A4 手选继承 | 从实现类菜单选择 Real，成功展开其继承的 Parent.go 和 leaf |
| A5 类名冲突 | one.Service、two.Service、业务 Actor 与虚拟起点彼此分开。检查了 PlantUML 别名及两处匿名类的独立调用 |
| A6 未使用的局部类、匿名类 | 声明未调用的 never 不出现，匿名对象调用一次只出现一次 leaf。原 Lambda 和回调父节点用例通过 |
| A7 SDT | 正常往返通过。空文件、损坏 JSON、缺少右括号、多根、缺少字段等输入被拒绝。失败保留原模型 |
| A8–A10 设置与配色 | 重置撤销未提交的变更，应用后不再误报修改。删除所选配色行，左方括号等字符不会造成正则错误，PNG 正常导出 |
| A11 统计与方法引用 | 隐式默认构造器不再误计为未解析。局部 this::leaf 通过函数式接口调用可到达 leaf |
| 入口、取消与性能 | 参数副本隔离、取消写入保留原文件、重复调用导航通过。600 个平级调用共 601 个节点，本次成品分析 508 毫秒。1003 个重复分支叶子均保留。超大图缩放为 6786 × 3562，72 个分块共 279862920 像素。另以 120 次调用的图逐像素对比分块及整图 |
| Kotlin 与 Java | 新增真实 Kotlin 源文件入口调用 Java Worker 的测试，1、2、3 层分别生成 2、3、4 个节点，检查了 SDT 布局和边界叶子 |

原始输出在发行目录 evidence 中。audit-output 下的 empty.sdt、truncated.sdt 和 invalid.sdt 是故意构造的异常输入。原有 review-output 中的 getter-default.puml 为显式使用旧过滤策略的测试结果。

## 图形界面验证

在已有隔离沙箱中备份 1.5.2 测试包，从磁盘解压交付 ZIP，使用 runIde -x prepareSandbox 启动目标 IDE。日志确认同时加载 Legacy 1.5.3 与 Community 1.0.0，保留了沙箱旧设置 9 层。在 JDK 8 测试工程的 DelegationDemo.entry 上使用 Ctrl+Alt+Shift+Q，时序图成功展开两次 Task.run 到 Target.leaf。将深度设为 10 并在原标签 ReGenerate，底栏为 6 节点、0 达到上限、0 循环、0 未解析、接口匹配 2/2。双击 leaf 文字后编辑器状态栏定位到 Target.run 第 23 行第 13 列。IDE 正常退出，保存的深度为 10。

启动时 IDE 报告内置 com.intellij.gradle 的 GradleJvmSupportMatrix 初始化异常，原因 IllegalArgumentException 25，与上次沙箱相同。未更改该内置插件。未发现 Legacy 的重复注册、类缺失或加载错误。日志另有 Gradle 本地连接警告，构建及 Verifier 正常完成。

## 限制

- 未在用户日常 IDE 上安装，未测试商业版共存、Ultimate、K2、用户业务源码或 IDEA 2019 同项目对比。旧 Community 与商业版若已冲突，应另行禁用旧 Community。保留内置 Java 和 Kotlin K1 插件。
- 静态分析仍无法保证还原反射、代理、异步框架、跨方法别名及运行时注入。方法引用分析以可确定的接收对象为限。匿名类标识含源码位置，已有旧图不会自动补回缺失调用。配色以星号作通配符，旧正则规则可能需调整。
- 文件错误、取消及设置回滚主要由自动化用例验证，未逐一手动点击所有文件对话框、模拟源码删除或 GUI 中途取消。宽图优化不代表任意规模工程都能即时生成。1.5.1 原有导出范围为 PNG、PlantUML 和 SDT，不含后续版本的新格式。
