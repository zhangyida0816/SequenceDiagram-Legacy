# SequenceDiagram Legacy 1.5.6.2

Unofficial port of VanStudio SequencePlugin 1.5.1 for IntelliJ IDEA 2024.2.1.

1. Wait for indexing to finish. Place the caret on a Java method name and use **Tools → SequenceDiagram Legacy 1.5.6.2** or **Ctrl+Alt+Shift+Q**.
2. Open **Settings** in this window to change the call depth (1–10, default 5), filters or Smart interface. Use **ReGenerate** on the original tab to apply changes.
3. Double-click a call to open its source. Right-click an interface to select an implementation. Check the status line for depth, recursion and unresolved calls.
4. Save a diagram as SDT, export a PNG or write PlantUML text. **Open Diagram** on this tab reloads an SDT. Navigation in a saved Java diagram depends on matching project sources. Generate again from source to refresh a saved diagram.

Static analysis cannot predict every runtime target. An unused Lambda can still be previewed. Kotlin K1 support is experimental. The plugin runs locally and needs no account.

[Original project documentation](https://vanco.github.io/SequencePlugin)
