# SequenceDiagram Legacy 1.5.6.1 横向滚动修复验证

2026-12-22 · Windows · IDEA Community 2024.2.1 (IC-242.21829.142)

## 问题与范围

底部滚动条向右拖至末端，类名框与生命线错开。主体画布为末尾调用预留了宽度，顶部原先只计算到最后一个类名框。重新布局时，顶部的可滚动范围较短，会提前停止。

本版在 Display.java 中让顶部和预览使用主体的完整宽度。保留原有布局、末尾自调用空间、调用链生成、过滤、导航、文件格式和导出逻辑。旧 SDT 可直接重新打开。此次只验证滚动修复及现有回归集，不对其他版本审查中的分析问题作出结论。

## 版本与构建

- 上游 VanStudio SequencePlugin 1.5.1，v1.3.x 的 `f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78`。沿用 Apache 2.0 及原作者署名。
- 基于本地 Legacy 1.5.6 的 `092d8c9802e9b495a29e089db85f3a57b6551d68`，修复分支 `fix/legacy-1.5.6-drag`。插件 ID 为 `local.sequence.legacy151`，兼容范围 242 至 242.*。
- Temurin JDK 21、Gradle 8.10.2、IntelliJ Platform Gradle Plugin 2.2.1，使用缓存和本地目标 SDK 离线执行 clean test buildPlugin verifyPlugin。19 个任务执行成功。Plugin Verifier 1.384 的结论为 **Compatible**。
- 安装包 `SequenceDiagram-Legacy-1.5.6.1-IDEA2024.2.zip`，SHA-256 为 `30b2d1a9759849d84f04223e26f6794768046205a16463d62df64b37caf9d7c2`。包内为一个插件 JAR，含许可证及 NOTICE。

## 对照测试

使用旧版成品 ZIP 运行新增测试，确认四项均可复现。以下为测试窗口中的水平偏差，单位为 Swing 逻辑像素。用户录屏只用于确定操作和现象。

|场景|1.5.6 右端偏差|1.5.6.1 右端偏差|
|---|---:|---:|
|跨类调用|86|0|
|单个类的长自调用|415|0|
|末尾类的长自调用|492|0|
|向插件滚动条发送鼠标拖动事件|87|0|

- HorizontalDragTest 检查不同宽度的窗口、无须横向滚动的宽窗口、拖到末端继续增加滚动值、向左回拖。验证实际显示区域原点。
- MouseDragTest 使用 JBScrollPane、JBScrollBar 和插件的 MyButtonlessScrollBarUI。模拟按下滑块、移至最右侧、继续拖出 10、100、400 像素、返回左端并松开，循环 5 次。旧包第一次到右端时主体位置为 194，顶部为 107。修复包每次均对齐并可返回起点。
- 另用 1.5.6 的 ReleaseDemo.sdt 独立执行相同的鼠标测试，右端各位置均为主体 894、顶部 894。记录与测试源文件随交付目录的 evidence 提供。

## 测试边界

Gradle 测试 249 项，失败、错误、跳过均为 0。解压最终 ZIP 后使用本地 JBR 执行 Test-Zip.ps1 -Stress，253 项通过，包含上述 249 项及 4 项补充测试。旧 SDT 单独测试 1 项通过。复测命令见 BUILD.md。

本次使用 IDEA 测试框架及无窗口 Swing 组件发送鼠标事件，没有在用户电脑的完整 IDEA 窗口手动拖动，未实测不同显示器缩放比例。未修改日常 IDE 配置或业务工程。安装后可打开原图，将水平滑块拖到最右端后继续拖动，再向左返回，观察末尾类名框中心和虚线是否保持重合。

[1.5.6 历史验证记录](TEST_REPORT-1.5.6.md) 仅适用于旧包。
