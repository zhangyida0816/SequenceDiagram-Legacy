# SequenceDiagram Changelog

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