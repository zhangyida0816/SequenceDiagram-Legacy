# SequenceDiagram Legacy 1.5.6.4

## Compatibility update

| IDEA release line | Plugin version | Language |
| --- | --- | --- |
| 2024.2 (242.*) | [1.5.6.3 (original release source)](https://github.com/zhangyida0816/SequenceDiagram-Legacy/tree/dcfe8e6588f5193947d27932f9e40d58e11f7f7c) | Java + experimental Kotlin K1 |
| 2024.3–2026.3 (243–263.*) | 1.5.6.4 Java compatibility candidate | Java |

This update removes the dependency on Kotlin K1 internal resolution APIs that are absent in modern IDEA releases. Existing Java sequence-diagram functionality, settings, keymap, SDT files, plugin ID and Apache-2.0 attribution are retained. Java 8 projects continue to use JDK 8; the plugin itself runs on the IDE's JBR.

The compatibility matrix checks actual IDE builds with JetBrains Plugin Verifier; see the GitHub Actions **IDEA compatibility matrix** for verified results. Range declarations are not by themselves proof of runtime compatibility. Use the Marketplace version matched to your IDE. Version 1.5.6.3 remains available for 2024.2; experimental Kotlin K1 is supported only in that release. Kotlin K2 is not supported in the newer package.

The historical installation and feature guide below describes the 2024.2 release; on modern IDEA, install the 1.5.6.4 Java ZIP instead and omit Kotlin-specific instructions.

JetBrains Marketplace 使用独立名称 Legacy Java Sequence Builder，仍沿用原有插件 ID 和界面入口，原 1.5.6.2 工具窗口及菜单名称保持不变，防止已有布局和设置受影响。此次仅更新发行元数据和图标，功能沿用 1.5.6.2。非 VanStudio 官方产品或当前商业 SequenceDiagram 的扩展。

适用于 Windows 上的 IntelliJ IDEA 2024.2.1（实测 Community IC-242.21829.142）。原作者为 VanStudio。本版基于 [SequencePlugin 1.5.1 源码](https://github.com/Vanco/SequencePlugin/tree/f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78) 维护，属于非官方兼容分支。保留 Apache License 2.0、原始署名与说明，见 LICENSE、LICENSE-APACHE-2.0.txt 和 NOTICE.txt。

1.5.6.2 修复 1.5.6.1 在最右端仍可能出现的偏移。顶部和主体按各自可见区域计算滚动范围，兼容竖向滚动条占用空间或覆盖画布的布局。调用链分析和深度设置沿用 1.5.6。

## 安装或升级

1. 在 IDEA 打开 **Settings → Plugins → 齿轮 → Install Plugin from Disk**。选择 **SequenceDiagram-Legacy-1.5.6.3-IDEA2024.2.zip**，确认后重启。保留 ZIP 原样，另一个带 source 的 ZIP 仅供开发。
2. 已安装 Legacy 1.5.1 至 1.5.6.2 的用户直接升级。插件 ID 仍为 `local.sequence.legacy151`，沿用已有设置。确认工具窗口和菜单标注 **Legacy 1.5.6.2**。已有 SDT 可直接打开，滚动对齐修复无需重新生成。
3. 启用 IDEA 自带的 Java 和 Kotlin 插件，并使用 Kotlin K1 模式。业务项目继续使用 JDK 8。插件在 IDEA 自带的 JBR 中运行，使用者无需另装 JDK 21，也无需账号、订阅或在线服务。
4. Legacy 与 Community 的 ID、类名、设置文件均隔离。若此前已因 `local.sequence.community` 重复注册而无法启动，先退出 IDEA，只将旧 **SequenceDiagram-Community** 目录移出 2024.2 对应的 plugins 目录并备份。不要重置整个 IDE。Legacy 升级不会修复其他插件之间已有的冲突。对比结果时可暂时禁用其他同类插件，避免选错菜单。
5. 如需回退，先保存图和设置，卸载本版后用相同流程安装之前保存的 Legacy ZIP。请勿在插件目录同时放多份同 ID 的 Legacy。

## 生成与定位

等索引完成，把光标放在 Java 方法名上，使用 **Tools → SequenceDiagram Legacy 1.5.6.2** 或 **Ctrl+Alt+Shift+Q**。工具窗口左侧的 **Settings** 可调节深度与过滤。在原图标签点击 **ReGenerate** 会读取最新设置，保留该图手动指定的实现和排除项。双击调用文字可跳至源码，右键可排除类、排除方法或指定接口实现。

- **Call depth** 默认 5，范围 1–10。入口为第 0 层，接口及其实现可以各显示一个节点，进入实现不额外消耗深度。没有按固定节点总数静默截断的规则。内存不足会终止本次生成并显示提示，建议减小深度、缩小分析入口或排除无关包。
- **Smart interface** 默认关闭。明确的赋值、对象别名、构造参数、常量数组下标、工厂返回值及回调在关闭时也会分析。开启后还会尝试推断调用路径之外可确定的字段初始化。多个实现无法区分时，检查声明和源码，必要时右键手选。手选对当前图中该接口生效。
- **Display only project classes** 默认开启。**Skip simple field access only** 只隐藏简单读写，保留包含其他调用的访问器。**Show all getters/setters** 显示全部，**Skip all getters/setters (legacy)** 沿用原版过滤。也请核对私有方法、构造器、全局排除列表及该图的临时排除。
- **Nodes** 含入口。**At limit** 记录达到深度边界的调用，包括边界上的叶方法。**Cycles** 为已阻止的回环。**Unresolved calls** 表示没有可靠解析的调用。**Interfaces/abstract** 列出匹配、歧义和未匹配数量。悬停可查看过滤计数。匹配数不代表静态推断一定符合运行时。
- 静态图不会执行业务代码。反射、容器注入、动态代理、复杂分支和异步时序可能导致结果不完整。未被实际调用的 Lambda 可能显示声明体预览。Kotlin K1 仍是实验功能，K2 不在本版本适用范围内。

## 文件和导出

- 工具栏可保存 UTF-8 的 SDT。在 **Welcome → Open Diagram** 重新加载。历史图可以导出 PNG 和 PlantUML，Java 导航依赖当前工程的类名和方法签名。源文件变化、重载、匿名类或多个调用位置无法唯一还原时，可能回到方法声明或无法跳转。
- 文件损坏、读取超过当前可用内存预算或导入的 SDT 嵌套超过 256 层会报错并保留已有图。此限制只用于保护历史文件读取。正常代码分析的深度由 1–10 层设置控制。
- 图像过大时可缩为单张 PNG、原尺寸分块打包或取消。分块按行列编号，最大 2048 × 2048。建议使用支持原子替换的本地磁盘。PlantUML 文本导出无需 PlantUML 程序，取自最近成功生成或加载的快照。
- 版本范围沿用 1.5.1 的 SDT、PNG 和 PlantUML。后续分支的 SVG、JPEG、TIFF、Mermaid 导出未纳入本版。配色规则中的星号为通配符，其余字符按字面匹配。

## 用 Java 8 示例验收

将源码包中的 sample-java8 作为独立 Java 工程打开，指定 src 为源码根。深度设为 10，开启 Smart interface，保留其余默认设置。

1. 在 `demo.ReleaseDemo.entry` 生成。末端业务方法应依次为 redLeaf、blueLeaf、childLeaf、childLeaf、childLeaf、getterLeaf、parentLeaf、blueLeaf。直接运行 demo.ReleaseDemo 可以核对顺序。双击第二次 holder.port.go() 应到第二个调用位置。
2. 在 `demo.Example.step0` 分别以 1、5、10 层生成普通链。在 `demo.Example.deep` 查看九个接口转发，深度 10 可见末端 Worker.leaf。
3. 在 `demo.DelegationDemo.entry` 查看 Wrapper 和 Target 的分派。用 `demo.DispatchDemo` 和 `demo.StabilityDemo` 检查回调、别名及字段改写。另有 78 个独立 Java 8 例子在 validation/dispatch 中。
4. 保存 SDT，重新打开后导出 PNG 和 PlantUML。如果要应用新版分析结果，回到源方法生成新图。

[编译与复测](BUILD.md) · [验证报告](TEST_REPORT.md) · [修改记录](CHANGELOG.md)
