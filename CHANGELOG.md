# SequenceDiagram Changelog

## 1.5.6.4 — Java compatibility update

- Target IDEA build lines 243–263 with Java sequence-diagram functionality retained.
- Remove obsolete Kotlin K1 dependency and prevent non-Java diagrams in this release. Version 1.5.6.3 remains the 242 release with experimental K1.
- Add a CI verification matrix for actual stable IDE builds; do not publish until compatible verdicts are confirmed.

## 1.5.6.3

- Independent Marketplace listing name and original icon, with upstream Apache-2.0 attribution retained.
- Retains the 1.5.6.2 plugin ID, UI entry points and runtime behavior.

# SequenceDiagram Changelog

## 1.5.6.2 Legacy for IDEA 2024.2.1 (2026-12-23)

- 修复竖向滚动条占用画布空间时，拖到最右端仍偏移一个滚动条宽度的问题。根据实际可见宽度差调整顶部，不改图本身的宽度和导出尺寸。
- 将鼠标拖动用例纳入常规测试。使用插件的 SequencePanel、两根滚动条和右下角按钮，覆盖不同宽度、覆盖式滚动条及往返拖动。
- 插件 ID、已有设置、调用链分析、文件格式均不变。

## 1.5.6.1 Legacy for IDEA 2024.2.1 (2026-12-22)

- 类名框、生命线和缩略图采用相同的图宽。拖动到最右端时，顶部不再提前停止，末尾自调用所需的空间仍然保留。
- 新增普通调用、自调用、窗口尺寸变化和滚动条越界往返的回归测试。
- 沿用 1.5.6 的插件 ID、设置、调用分析和文件格式。

## 1.5.6 Legacy for IDEA 2024.2.1 (2026-12-16)

- 按对象追踪字段、别名、数组、可变参数与回调。保留表达式求值时的接收者与实参，处理字段替换、工厂及泛型返回值、重复包装和构造注入。可能逃逸或改写的值保守处理。
- 修正匿名类及外部对象捕获、父类显式或隐式构造、实例初始化和构造器引用。按实际实现判断业务 getter，区分真实循环和不同对象间的转发。保留未使用的 Lambda 预览，避免字段、数组和工厂回调重复展示。
- 恢复历史 SDT 的 PlantUML 导出与 Java 导航。对文件读取、异常嵌套、内存和取消操作增加保护。修复表头宽度、旧选择引用及延迟打开期间的生命周期问题。
- Kotlin K1 跳过未调用的声明，按实参使用默认值，区分同名局部函数，补入构造、私有方法、包、类及方法过滤。实时调用点和方法声明保留源码指针。
- 在 IDEA 工具窗口内改用平台文件选择、保存、消息和颜色对话框，修正粘贴文件路径时出现的线程上下文异常。独立查看器保持原有 Swing 流程。
- 新增 Java 8 样例 ReleaseDemo、78 组可运行调用场景和边界测试，复用原有回归。固定构建产物的排序和时间戳。插件 ID、离线运行、默认深度 5、可选范围 1–10 不变。

## 1.5.5 Legacy for IDEA 2024.2.1 (2026-12-16)

- 按方法引用捕获时的对象或未绑定引用的首个实参选择重写方法。保留 super、静态方法、构造引用和实参位置。跟踪简单工厂返回值和返回 this 的调用链。
- 识别方法引用与简单 Lambda 引发的字段改写。按代码块、字段及接收者复用上次读取之后的分析，遇到可能逃逸、条件改写或反向追踪时不套用过期结果。
- 对实际方法、接收者和实参绑定相同的重入执行循环保护。允许不同类型的有限转发，仍遵循 1–10 层深度和原有过滤规则。
- 补齐隐式父类构造及实例初始化顺序。检查 Lambda 的局部别名，避免 Kotlin 局部具名函数仅声明时就出现在图上。载入设置及打开面板时校正越界深度。
- 纳入 29 项独立复现、18 项补充回归、字段性能测试及 Java 8 示例 StabilityDemo。插件 ID、默认深度 5、离线运行和原有授权声明不变。

## 1.5.4 Legacy for IDEA 2024.2.1 (2026-12-16)

- 修复普通父类引用和泛型重写的分派。继承模板方法携带实际接收者，按调用路径传递参数，支持局部别名及类型转换。
- 方法引用按函数式接口签名匹配，区分接口默认方法和回调。按对象追踪字段写入，识别直接改写字段的方法，遇到不确定的副作用停止沿用旧值。
- 展开显式与隐式构造的实例初始化逻辑。this(...) 委托只执行一次初始化，静态初始化不计入实例。修复不同包下同名构造器的过滤和按名查找。
- 在深度边界按实际目标判断循环。为 Kotlin 匿名函数生成稳定的源位置名称，恢复父调用上下文。
- 将上一轮 22 项审查用例和 11 项补充用例纳入 Gradle 和 ZIP 回归，新增 Java 8 示例 DispatchDemo。继续沿用原插件 ID、原有设置、默认 5 层和 1–10 层范围。

## 1.5.3 Legacy for IDEA 2024.2.1 (2026-12-15)

- 修复装饰器链误判循环、字段重赋值、默认方法、显式 super 和手选继承实现。增加局部方法引用解析，调整隐式构造器统计。
- 分开处理方法声明和调用点。不同匿名类、不同包的同名类和业务 Actor 拥有独立标识，导出 PlantUML 使用唯一别名。
- 载入 SDT 前预先验证并排版。文件读写转入可取消任务。设置页隔离草稿与生效值，修正配色删除和通配符处理。
- 入口使用 PSI 智能指针。手动排除和指定实现仅在生成完成后生效。为宽图增加对象索引、方法嵌套与深度索引，复用同次分析中的分派结果。
- 保留 Kotlin 转入 Java 时已消耗的深度，修正边界上的空方法描述。纳入 25 个独立审查用例及 8 个附加用例，新增 Java 8 装饰器示例。

## 1.5.2 Legacy for IDEA 2024.2.1 (2026-12-15)

- 按调用位置和接收变量识别接口实现，分开处理手动选择和自动推断。恢复每个分支、匿名类和 Lambda 的父调用，区分同签名回调。
- 修复重复调用跳转、链式调用重复访问及包名前缀误排。默认只过滤简单字段访问器，保留旧模式。
- ReGenerate 同步最新设置，保留图内手动策略。增加深度、过滤、回环和实现匹配统计。
- PlantUML 使用当前图快照。加入空结果保护、临时文件与原子替换，透传取消。将生成布局、PNG 渲染等移至后台，超大图片支持缩放和分块。
- 增加 11 项审查用例、8 项修复回归测试和两项可选成品压力测试。保持 Legacy 插件 ID 与原有配置存储。

## 1.5.1 Legacy for IDEA 2024.2.1 (2026-12-15)

- Based on Vanco/SequencePlugin f3c0c552c4d325d9c81bb06f704cebf7a7c4fb78. Unofficial Apache-2.0 port.
- Build with Gradle 8.10.2, IntelliJ Platform plugin 2.2.1, JDK 21 and IDEA IC-242.21829.142. Disable publishing.
- Isolate packages, plugin and action IDs, tool window, icons, settings services and persistent state. Use Ctrl+Alt+Shift+Q.
- Adapt platform service lookup, action updates, annotation builder, logging, stack containers, Swing APIs and Markdown rendering. Avoid changing the IDE look and feel for PNG export.
- Run index queries in background read actions and return to the UI thread to open editors.
- Preserve 1.5.1 Java depth accounting and filters. Add Java 8 fixture, IDE integration tests and ZIP-based tests.

## Upstream history

## [Unreleased]
### Added
- Kotlin support(experimental)
  - Support generate JavaCall deeply
- UI improvements
  - Add to Project view popup menu

### Changed
- Change `README.md` add some description in where to find section.

### Fixed
- http://vanco.github.io/SequencePlugin can not open #96
- NPE when generate some kotlin in Java.

## [2.1.0]
### Added
- Use `org.jetbrains.changelog` gradle plugin `1.0.0` to manage changelog file.
- Kotlin support(experimental)
  - Support generate topLevel function
  - Support generate PrimaryConstructor and SecondaryConstructor
  - Support generate No Constructor Class
  - Support generate JavaCall
  - Code navigation is Not Implement Yet
- UI improvements
  - Use vector icons.
  - Add Generate sequence diagram intention.
  - Add Icon to Toolbar.
  - Add Settings Icon.

### Changed
- Move changelog from `README.md` to `CHANGELOG.md` 
- Add some missing `@Override` annotations in `ConfigurationOptions.java`(And it seems that SequenceDiagram support the 
  2021.1 IDEA platform now ?)
- Build for 2021.2 
- Change to gradle kotlin script.
- Place inside method will generate sequence diagram for enclosed method.
- Place at class name or anywhere other than method will popup method list to choose.

### Fixed 
- Issue #81 IndexOutOfBoundsException
- Issue #82 Null pointer exception after double-click in the diagram
- Issue #88 Exported PlantUML is zero-length for reopened SDT files

## [2.0.6]
### Fixed
- bug：cannot save sequenceSettingsState #70
- Cannot add SequenceDiagram to Android Studio 4.1.1 #69

## [2.0.5]
### Added
- Export PlantUML file.

### Fixed
- [Feature Request] export puml file #56

## [2.0.4]
### Changed
- Rebuild for 203.*

## [2.0.3]
### Fixed
- Fix NPE issue when click the diagram load from .sdt file.

## [2.0.2]
### Added
- Add save to file feature, you can save diagram to `*.sdt` file.
- Load `.sdt` file to view the graph.

### Changed
- Merged pull request #58 and now you can add object color overlay.

## [2.0.1]
### Changed
- Filled arrows for synchronous messages. #47
- Refine Method Info Tips.

## [2.0.0]
### Changed
- New Plugin version support 2020.x

## [1.3.0]
### Fixed
- fix #38: Lambda Expression.

## [1.2.8]
### Fixed
- fix#34: Can we export the whole call stack to a text file.

## [1.2.7]
### Fixed
- fix#26: Dead loop when generate Wrapper Patten class. fix issue when disable smartInterface option.

## [1.2.6]
### Fixed
- fix#22: PNG export.

## [1.2.5]
### Fixed
- fix#20: Export PNG cropped method names.

## [1.2.4]
### Added
- Add sequenceSettingsState for method call name, It's now showing in simple/full format.

## [1.2.3]
### Added
- Add abstract class support.

## [1.2.2]
### Fixed
- hotfix: #10 NPE when visitNewException.

## [1.2.1]
### Fixed
- hotfix: NPE when process local variable's initializer. Show bird view icon in lower right corner.

## [1.2.0]
### Added
- new feature: Smart Interface, List implementation of interface in project, user can choose one to 
  show in sequence diagram. If only one implementation found, it will show automatically. 
  
## [1.1.0]
### Fixed
- fix issue #3 support parameter is anther method call, fix issue #4 support pipeline call.

## [1.0.9]
### Fixed
- fix issue #1 recognise more generic method definition, fix issue #2 show popup menu on mac and linux.

## [1.0.8]
### Changed
- Refine not to call "@Deprecated" methods. Add Exclude Settings. Change the name to SequenceDiagram. 

## [1.0.7]
### Changed
- Remove "com.intellij.diagram" dependency. 

## [1.0.6]
### Fixed
- HotFix: add missing res file in version 1.0.5.

## [1.0.5]
### Changed
- Narrow the plugin support product list to java.

## [1.0.4]
### Fixed
- fix bug: go to source issue

## [1.0.3]
### Fixed
- fix bug: NPE when call psiMethod.getContainingClass() on enum class.

## [1.0.2]
### Added
- Add Sequence Diagram... menu under the Tools menu and Editor popup menu group with Diagram.

### Fixed
- fix bug: method name with generic type.