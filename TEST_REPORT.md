# SequenceDiagram Legacy 1.5.2 验证报告

2026-12-15 在 Windows 11 上完成。目标为 IntelliJ IDEA Community 2024.2.1，IC-242.21829.142。交付包为 SequenceDiagram-Legacy-1.5.2-IDEA2024.2.zip。

- 官方 Vanco/SequencePlugin 的 v1.3.x 分支提交 f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78，原项目版本 1.5.1，许可 Apache-2.0。按后续指定使用 1.5.1 基线，未混入后来的 AGPL 版本。
- 审查基线 f0120ebf16756c48e4a4d6f7b78a3a0cc0a7628b，修复分支 legacy/idea-242-1.5.2。发行目录 COMMITS.txt 首行是修复提交，CHANGED_FILES.txt 列出相对基线的全部修改。
- 成品 SHA-256 为 B4466A610B8B5416DEBCBD0B28562763E2013BC83CEB9B1CD6A8AACDEA37F651。ZIP、JAR 的 CRC 正常，沙箱加载的 JAR 与 ZIP 内的文件逐字节相同。描述符 ID 为 local.sequence.legacy151，版本 1.5.2，范围 242 至 242.*。JAR 包含 LICENSE、LICENSE-APACHE-2.0.txt 和 NOTICE.txt，类文件主版本为 65。

## 构建和实际运行

| 验证 | 结果 |
| --- | --- |
| Temurin 21、Gradle 8.10.2、IntelliJ Platform Gradle Plugin 2.2.1、指定本机 IC SDK | 离线执行 clean、buildPlugin、test、verifyPlugin 成功，19 个任务执行，3 分 28 秒 |
| Plugin Verifier 1.384 | IC-242.21829.142 返回 Compatible |
| Gradle 测试 | LegacyTest 8、ReviewTest 11、RepairTest 8 均通过，无跳过。旧 1.5.1 审查中失败的 8 项本次全部通过 |
| 独立成品测试 | Test-Zip.ps1 用 JBR 21.0.3 从解压的成品加载插件，仅编译测试代码。27/27 通过，16.593 秒。追加 -Stress 后重新运行，共 29/29 通过，58.237 秒，两个数字有重叠 |
| Java 8 工程 | 用 Corretto 1.8.0_514 的 javac 和 java 编译、运行独立示例，输出 Java 8 OK。IDE 测试使用 Java 8 PSI，开发 JDK 不改变业务项目配置 |
| 真实图形界面 | 将 ZIP 解压到隔离的 IDEA 插件目录，沿用 Legacy 1.5.1 配置。与 Community 1.0.0 同时加载。IDE 启动，打开 Java 8 示例并在 step0 生成图，工具窗口正常。原深度 10 保留，末端 step10，11 个节点。设置改为 9 后，同一标签 ReGenerate 显示 step9，10 个节点。双击 step9 文字定位到 step8 中第 35 行。IDE 正常退出 |

## 审查问题与回归结果

| 场景 | 结果和证据 |
| --- | --- |
| 同一接口多个实例、赋值变化、手动覆盖 | dispatch.puml 分别指向 Red.redLeaf、Blue.blueLeaf，manual.puml 只选择 Red。局部重新赋值、字段和构造器直接初始化测试通过 |
| 两个接口共享候选类、回调和链式调用 | branches.puml 的 A 选 Both、B 选 Other。lambdas.puml 保留 one、two，anonymous.puml 的 after 回到外层。pipeline.puml 中 first 只出现一次 |
| 过滤与导航 | 排除 demo.order 及其子包后仍保留 demo.ordering。第二次 send(2) 的序号查找和 PSI 指针均正确。默认保留 getTotal 内的 calculate。getter-default.puml 专门演示旧版全过滤，getter-included.puml 为不过滤，当前默认行为由 testDirectAccessors 验证 |
| 快照与刷新 | 对照 panel.sdt、export.puml，导出没有额外加入 Blue。刷新读取新深度并保留手选实现和当前图的排除项。测试覆盖 .sdt 保存、读取及 PNG、PlantUML 导出 |
| 递归与规模 | 1、5、10 层，九段单实现接口链，自递归及互递归通过。600 个平级调用加入口共 601 个节点，首次成品测试该项 361 毫秒。另有 1001 次直接调用及两处分支，全部 1003 个 leaf 均存在。没有按节点总数截断 |
| 超大 PNG | 240 个类的图为 23091 × 12120，原图像素需 1119451680 字节。原尺寸单张在分配前拒绝并保留原文件。缩放图 6786 × 3562 可正常解码。72 个分块逐张读取后共 279862920 像素，与原尺寸相符。未逐像素比对视觉内容 |
| 写入失败与取消 | 对空内容、模拟写入异常、写入临时文件后抛出 ProcessCanceledException 分别检查原文件，均保持原内容。最后一种验证异常透传和文件保护，没有在 GUI 中点击取消 |

发行目录 evidence 下包含构建摘录、成品测试日志、验证报告、GUI 日志摘录及 sample-output、review-output、stress-output 三组输出。复测步骤见 BUILD.md。

## 边界与风险

- 运行逻辑在本机执行，无远程授权或在线分析。测试使用离线 Gradle 和成品测试进程的不可用 HTTP/HTTPS 代理，未物理断网或抓包。GUI 测试用隔离目录解压安装，未在用户日常 IDE 中执行从磁盘安装，也未与商业版同启。若旧 Community 与其他插件已冲突，需另行禁用旧 Community。
- GUI 日志有内置 com.intellij.gradle 的 GradleJvmSupportMatrix 初始化异常（IllegalArgumentException 25）及序列化警告。启动、生成和导航仍完成，未发现本插件重复注册或加载异常。未针对该内置组件作改动。
- 验证限于 IC 2024.2.1 和 Java 示例，未覆盖 Ultimate、Kotlin 生成、用户业务工程、2019 同源码对照及所有文件选择对话框。需要内置 Java 和 Kotlin K1。Legacy 1.5.1 原有格式不含 SVG、JPEG、TIFF、Mermaid。
- 多实现无法静态确定时保留接口并报告歧义。代理、注入、反射等情况仍可能缺少运行时调用。超宽调用树仍消耗时间和内存，后台任务有可取消进度，不能保证任何规模都不卡顿。文件系统不支持原子替换时，导出可能失败，建议选择本地磁盘。
