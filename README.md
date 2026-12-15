# SequenceDiagram Legacy 1.5.3

非官方兼容版，面向 Windows 上的 IntelliJ IDEA 2024.2.1（242 系列）。基于 [VanStudio 原仓库的 1.5.1 源码](https://github.com/Vanco/SequencePlugin/tree/f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78) 修复和编译。该提交使用 Apache License 2.0，原始署名和许可见 LICENSE、LICENSE-APACHE-2.0.txt、NOTICE.txt。旧版原文见 README.upstream.md。

## 离线安装和使用

1. 如已装其他 SequenceDiagram，建议先禁用 Community 1.0.0，方便对比。若旧版重复注册导致无法启动，退出 IDEA，只把此前安装的 SequenceDiagram-Community 目录移出对应 2024.2 的 plugins 文件夹作为备份，再启动。无需重置 IDEA 或删除配置。新包不会修复其他两款插件之间已有的冲突。
2. 保持 IDE 自带 Java、Kotlin 插件启用，Kotlin 使用 K1 模式。即使只分析 Java，1.5.1 的入口也引用了 Kotlin 类。业务工程继续使用 JDK 8。插件使用 IDE 的 JBR，无需另装 JDK 21。
3. 打开 Settings → Plugins → 齿轮 → Install Plugin from Disk，选择 SequenceDiagram-Legacy-1.5.3-IDEA2024.2.zip，确认后重启。不要选源码包。与本地 Legacy 1.5.1、1.5.2 共用插件 ID local.sequence.legacy151，直接升级并保留原设置。NOTICE.txt 中的 1.5.1 指移植基线。
4. 等项目索引完成，把光标放在 Java 方法名上，使用 Tools → SequenceDiagram Legacy 1.5.3 或 Ctrl+Alt+Shift+Q。快捷键被输入法占用时请用菜单。核对工具窗口名称含 Legacy 1.5.3。
5. 工具窗口左侧 Settings 中设置 Call depth，默认 5，可选 1–10。修改后点原标签的 ReGenerate。此操作使用最新的深度、过滤和 Smart interface 设置，同时保留该图手动选择的实现与排除项。双击调用文字跳转到调用处。
6. 对比同一段代码时，核对 Display only project classes、访问器过滤、Skip private methods、Skip constructors、Smart interface 和 Settings → Tools 下的排除列表。默认仅项目内，Smart interface 默认关闭。默认 Skip simple field access only 保留调用其他业务方法的访问器。要查看全部可选 Show all getters/setters，要复现 1.5.1 的过滤可选 Skip all getters/setters (legacy)。
7. 同一接口存在多个实现时，可启用 Smart interface 辅助分析局部重新赋值、字段和构造器初始化。关闭时仍保留局部声明直接 new 的识别。遇到不确定的多实现，可在图上右键手动指定。手动策略对该图中的同一接口生效，优先于自动推断。
8. 底栏的 Nodes 包含入口。At limit 表示达到深度边界的调用数，Cycles 为递归回环，Unresolved calls 表示未解析调用。Interfaces/abstract 列出匹配、歧义及未匹配情况。鼠标停在底栏可查看各类过滤计数。静态分析无法保证还原反射、动态代理、框架注入等运行时行为。

配色规则以星号作为通配符，其余字符按字面匹配。若之前用过正则表达式，请改用类名或包名通配符。遇到无效或截断的 .sdt 文件，打开操作会停止并保留原图。已经在旧图中缺失的调用需从源码重新生成。

超大 PNG 可选择缩小为单张 PNG、按原尺寸分块保存为 ZIP 或取消。分块按行列编号，最大 2048 × 2048。建议输出到支持原子替换的本地磁盘。PlantUML 取自最近成功生成的图，编辑代码后需要 ReGenerate 才能反映新代码。

时序图支持源码导航、鸟瞰、保存/加载 .sdt、导出 PNG 和 PlantUML 文本。导出 .puml 不要求安装 PlantUML。本分支保留 1.5.1 的功能范围，不包含后来版本增加的 SVG、JPEG、TIFF、Mermaid 导出。Kotlin 生成沿用上游实验实现。无需授权、登录或联网分析。

## 如何验证层数

独立示例在 sample-java8/src/demo/Example.java。选 step0 查看普通链，选 deep 查看九个单实现接口串联。设置 10 层时应看到 Impl9 到 Worker.leaf。接口及其实现会各显示一个节点，单实现的转入不额外消耗一层。深度不等于节点总数。旧算法仍会阻止递归回环。若比较同一个业务方法，请确保类路径、源码和索引一致。

针对多次转发同一接口的情况，打开 sample-java8/src/demo/DelegationDemo.java，从 entry 生成。仅显示项目类、保留默认其余过滤设置，调用深度设为 10。图应显示 Wrapper 和 Target，最终到达 leaf。统计为 6 个节点、接口匹配 2/2、循环 0。双击 leaf 标签应定位到 Target.run 内部的调用。

详见 BUILD.md、TEST_REPORT.md 和 CHANGELOG.md。
