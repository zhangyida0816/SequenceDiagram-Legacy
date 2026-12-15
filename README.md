# SequenceDiagram Legacy 1.5.1

非官方兼容版，面向 Windows 上的 IntelliJ IDEA 2024.2.1（242 系列）。直接从 [VanStudio 原仓库的 1.5.1 源码](https://github.com/Vanco/SequencePlugin/tree/f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78) 编译。该提交使用 Apache License 2.0，原始署名和许可见 LICENSE、LICENSE-APACHE-2.0.txt、NOTICE.txt。旧版原文见 README.upstream.md。

## 离线安装和使用

1. 如已装其他 SequenceDiagram，建议先禁用 Community 1.0.0，方便对比。若旧版重复注册导致无法启动，退出 IDEA，只把此前安装的 SequenceDiagram-Community 目录移出对应 2024.2 的 plugins 文件夹作为备份，再启动。无需重置 IDEA 或删除配置。新包不会修复其他两款插件之间已有的冲突。
2. 保持 IDE 自带 Java、Kotlin 插件启用，Kotlin 使用 K1 模式。即使只分析 Java，1.5.1 的入口也引用了 Kotlin 类。业务工程继续使用 JDK 8。插件使用 IDE 的 JBR，无需另装 JDK 21。
3. 打开 Settings → Plugins → 齿轮 → Install Plugin from Disk，选择 SequenceDiagram-Legacy-1.5.1-IDEA2024.2.zip，确认后重启。不要选源码包。插件 ID 为 local.sequence.legacy151。
4. 等项目索引完成，把光标放在 Java 方法名上，使用 Tools → SequenceDiagram Legacy 1.5.1 或 Ctrl+Alt+Shift+Q。快捷键被输入法占用时请用菜单。核对工具窗口名称含 Legacy 1.5.1。
5. 工具窗口左侧 Settings 中设置 Call depth，默认 5，可选 1–10。**改成 10 后请从方法名重新运行菜单命令**。旧标签的 ReGenerate 沿用建图时的参数。过滤、深度和配色独立保存，不会继承 Community 的配置。
6. 对比旧结果时也要对齐 Display only project classes、Skip getters/setters、Skip private methods、Skip constructors、Smart interface 和 Settings → Tools 下的排除列表。原版默认仅项目内、跳过 getter/setter，Smart interface 默认关闭。多实现存在歧义时，可关闭 Smart interface 后对接口右键选择实现。不能静态解析的调用可能缺失。

时序图支持源码导航、鸟瞰、保存/加载 .sdt、导出 PNG 和 PlantUML 文本。导出 .puml 不要求安装 PlantUML。本分支保留 1.5.1 的功能范围，不包含后来版本增加的 SVG、JPEG、TIFF、Mermaid 导出。Kotlin 生成沿用上游实验实现。无需授权、登录或联网分析。

## 如何验证层数

独立示例在 sample-java8/src/demo/Example.java。选 step0 查看普通链，选 deep 查看九个单实现接口串联。设置 10 层时应看到 Impl9 到 Worker.leaf。接口及其实现会各显示一个节点，单实现的转入不额外消耗一层。深度不等于节点总数。旧算法仍会阻止递归回环。若比较同一个业务方法，请确保类路径、源码和索引一致。

详见 BUILD.md、TEST_REPORT.md 和 CHANGELOG.md。
