// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151;

import com.intellij.icons.AllIcons;
import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.util.ThrowableComputable;
import java.util.function.Supplier;
import local.sequence.legacy151.impl.JavaSequenceNavigable;
import java.io.IOException;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiMethod;
import com.intellij.ui.components.JBScrollBar;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.UIUtil;
import icons.SequenceLegacy151Icons;
import local.sequence.legacy151.diagram.*;
import local.sequence.legacy151.generator.*;
import local.sequence.legacy151.generator.filters.*;
import local.sequence.legacy151.impl.EmptySequenceNavigable;
import local.sequence.legacy151.ui.MyButtonlessScrollBarUI;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.kotlin.psi.KtFunction;

import javax.swing.*;
import com.intellij.openapi.ui.Messages;
import local.sequence.legacy151.ui.DiagramFiles;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.Objects;

public class SequencePanel extends JPanel {

    private final Display _display;
    private final Model _model;
    private final SequenceNavigable navigable;
    private SequenceParams _sequenceParams;
    private CallStack snapshot;
    private final JLabel summary = new JLabel();
    private final com.intellij.psi.SmartPsiElementPointer<PsiElement> entry;
    private final com.intellij.openapi.project.Project project;
    private String _titleName;
    private final JScrollPane _jScrollPane;

    public SequencePanel(SequenceNavigable navigable, PsiElement psiMethod, SequenceParams sequenceParams) {
        super(new BorderLayout());

        if (navigable == null) {
            this.navigable = new EmptySequenceNavigable();
        } else {
            this.navigable = navigable;
        }

        project = psiMethod != null ? psiMethod.getProject()
                : navigable instanceof JavaSequenceNavigable java ? java.project() : null;
        entry = psiMethod == null ? null : com.intellij.psi.SmartPointerManager.getInstance(project)
                .createSmartPsiElementPointer(psiMethod);
        _sequenceParams = sequenceParams;


        _model = new Model();
        _display = new Display(_model, new SequenceListenerImpl());

        DefaultActionGroup actionGroup = new DefaultActionGroup("SequencerActionGroup", false);
        actionGroup.add(new ReGenerateAction());
        actionGroup.add(new SequenceParamsEditor());
        actionGroup.addSeparator();
        actionGroup.add(new SaveAsAction());
        actionGroup.add(new LoadAction());
        actionGroup.addSeparator();
        actionGroup.add(new ExportAction());
        actionGroup.add(new ExportPumlAction());

        ActionManager actionManager = ActionManager.getInstance();
        ActionToolbar actionToolbar = actionManager.createActionToolbar("SequencerToolbar", actionGroup, false);
        actionToolbar.setTargetComponent(this);
        add(actionToolbar.getComponent(), BorderLayout.WEST);

        MyButton birdViewButton = new MyButton(AllIcons.General.InspectionsEye);
        birdViewButton.setToolTipText("Bird view");
        birdViewButton.addActionListener(e -> showBirdView());

        _jScrollPane = new JBScrollPane(_display);
        _jScrollPane.setVerticalScrollBar(new MyScrollBar(Adjustable.VERTICAL));
        _jScrollPane.setHorizontalScrollBar(new MyScrollBar(Adjustable.HORIZONTAL));
        _jScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_ALWAYS);
        _jScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        _jScrollPane.setCorner(JScrollPane.LOWER_RIGHT_CORNER, birdViewButton);
        add(_jScrollPane, BorderLayout.CENTER);
        summary.setBorder(com.intellij.util.ui.JBUI.Borders.empty(3, 8));
        summary.setVisible(false);
        add(summary, BorderLayout.SOUTH);

    }

    public Model getModel() {
        return _model;
    }

    private <T> T background(Supplier<T> query) {
        return ProgressManager.getInstance().runProcessWithProgressSynchronously(
                (ThrowableComputable<T, RuntimeException>) query::get,
                SequenceService.PLUGIN_NAME, true, project);
    }

    private <T> T readDiagram(Supplier<T> query) {
        return background(() -> ReadAction.compute(query::get));
    }

    private record Analysis(CallStack tree, AnalysisStats stats) {}
    private record Generated(CallStack tree, String text, Display.Prepared layout, AnalysisStats stats) {}

    public void generate() { generate(_sequenceParams); }

    public void regenerate() { generate(_sequenceParams.refreshed()); }

    private void generate(SequenceParams options) {
        if (entry == null || project.isDisposed()) return;
        Generated result;
        try {
            result = analyze(options);
        } catch (DiagramTooLargeException error) {
            showFailure(error.getMessage());
            return;
        }
        if (project.isDisposed()) return;
        if (result == null) {
            showFailure("Cannot refresh this diagram. Generate a new diagram from the source method.");
            return;
        }
        // Only commit options after a completed analysis and layout.
        _display.install(result.text(), result.layout());
        _sequenceParams = options;
        snapshot = result.tree();
        _titleName = snapshot.getMethod().getTitleName();
        summary.setVisible(result.stats() != null);
        if (result.stats() != null) {
            summary.setText(result.stats().summary(options.getMaxDepth()));
            summary.setToolTipText(result.stats().details());
        }
    }

    private void showFailure(String message) {
        summary.setText(message);
        summary.setToolTipText(null);
        summary.setVisible(true);
    }

    private Generated analyze(SequenceParams options) {
        return background(() -> {
            var analysis = ReadAction.compute(() -> {
                PsiElement element = entry.getElement();
                if (!(element instanceof PsiMethod || element instanceof KtFunction)) return null;
                IGenerator generator = GeneratorFactory.createGenerator(element.getLanguage(), options);
                CallStack tree = generator.generate(element);
                return tree == null ? null : new Analysis(tree,
                        generator instanceof SequenceGenerator java ? java.stats() : null);
            });
            if (analysis == null) return null;
            String text = analysis.tree().generateSequence();
            return new Generated(analysis.tree(), text, Display.prepare(text), analysis.stats());
        });
    }

    public String generatePuml() {
        CallStack tree = snapshot;
        return tree == null ? "" : background(tree::generatePuml);
    }

    private void showBirdView() {
        PreviewFrame frame = new PreviewFrame(_jScrollPane, _display);
        frame.setVisible(true);
    }

    public String getTitleName() {
        if (_titleName == null) {
            return "Unknown";
        }
        return _titleName;
    }

    private void gotoSourceCode(ScreenObject screenObject) {
        readDiagram(() -> {
            resolveSource(screenObject);
            return null;
        });
    }

    private void resolveSource(ScreenObject screenObject) {
        if (project != null && project.isDisposed()) return;
        if (screenObject instanceof DisplayObject) {
            DisplayObject displayObject = (DisplayObject) screenObject;
            gotoClass(displayObject.getObjectInfo());
        } else if (screenObject instanceof DisplayMethod) {
            DisplayMethod displayMethod = (DisplayMethod) screenObject;
            gotoMethod(displayMethod.getMethodInfo());
        } else if (screenObject instanceof DisplayLink) {
            DisplayLink displayLink = (DisplayLink) screenObject;
            MethodInfo target = displayLink.getLink().getMethodInfo();
            if (target != null && snapshot != null && navigable instanceof JavaSequenceNavigable java
                    && java.openSite(snapshot.sourceAt(target.getNumbering().getName()))) return;
            gotoCall(displayLink.getLink().getCallerMethodInfo(),
                    displayLink.getLink().getMethodInfo());
        }
    }

    private void gotoClass(ObjectInfo objectInfo) {
        navigable.openClassInEditor(objectInfo.getFullName());
    }

    private void gotoMethod(MethodInfo methodInfo) {
        if (snapshot != null && navigable instanceof JavaSequenceNavigable java
                && java.openSite(snapshot.declarationAt(methodInfo.getNumbering().getName()))) return;
        String className = methodInfo.getObjectInfo().getFullName();
        String methodName = methodInfo.getRealName();
        List<String> argTypes = methodInfo.getArgTypes();
        navigable.openMethodInEditor(className, methodName, argTypes);
    }

    private void gotoCall(MethodInfo fromMethodInfo, MethodInfo toMethodInfo) {
        if (toMethodInfo == null) {
            return;
        }

        // Only first call from Actor, the fromMethodInfo is null
        if (fromMethodInfo == null) {
            gotoMethod(toMethodInfo);
            return;
        }

        if (isLambdaCall(toMethodInfo)) {
            navigable.openLambdaExprInEditor(
                    fromMethodInfo.getObjectInfo().getFullName(),
                    fromMethodInfo.getRealName(),
                    fromMethodInfo.getArgTypes(),
                    toMethodInfo.getArgTypes(),
                    toMethodInfo.getReturnType()
            );
        } else if (isLambdaCall(fromMethodInfo)) {
            LambdaExprInfo lambdaExprInfo = (LambdaExprInfo) fromMethodInfo;
            navigable.openMethodCallInsideLambdaExprInEditor(
                    _sequenceParams.getMethodFilter(),
                    lambdaExprInfo.getObjectInfo().getFullName(),
                    lambdaExprInfo.getEnclosedMethodName(),
                    lambdaExprInfo.getEnclosedMethodArgTypes(),
                    lambdaExprInfo.getArgTypes(),
                    lambdaExprInfo.getReturnType(),
                    toMethodInfo.getObjectInfo().getFullName(),
                    toMethodInfo.getRealName(),
                    toMethodInfo.getArgTypes(),
                    toMethodInfo.getNumbering().getTopLevel()
            );
        } else if (fromMethodInfo.getObjectInfo().hasAttribute(Info.INTERFACE_ATTRIBUTE) && fromMethodInfo.hasAttribute(Info.ABSTRACT_ATTRIBUTE)) {
            gotoMethod(toMethodInfo);
        } else {
            navigable.openMethodCallInEditor(
                    _sequenceParams.getMethodFilter(),
                    fromMethodInfo.getObjectInfo().getFullName(),
                    fromMethodInfo.getRealName(),
                    fromMethodInfo.getArgTypes(),
                    toMethodInfo.getObjectInfo().getFullName(),
                    toMethodInfo.getRealName(),
                    toMethodInfo.getArgTypes(),
                    toMethodInfo.getNumbering().getTopLevel()
            );
        }
    }

    private boolean isLambdaCall(MethodInfo methodInfo) {
        return Objects.equals(methodInfo.getRealName(), Constants.Lambda_Invoke);
    }

    private class ReGenerateAction extends AnAction {
        public ReGenerateAction() {
            super("ReGenerate", "Regenerate diagram", SequenceLegacy151Icons.PLAY_ICON);
        }

        public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
            regenerate();
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.EDT; }

        @Override
        public void update(@NotNull AnActionEvent e) {
            Presentation presentation = e.getPresentation();
            presentation.setEnabled(entry != null && !project.isDisposed() && entry.getElement() != null);
            if (entry != null && !presentation.isEnabled()) presentation.setDescription("Source no longer available");
        }
    }

    private void exportImage() throws IOException {
        String text = _model.getText();
        Color color = _display.getBackground();
        PngExporter exporter = background(() -> new PngExporter(Display.prepare(text), color));
        PngExporter.Mode choice = PngExporter.Mode.ORIGINAL;
        if (!exporter.fits()) {
            int answer = Messages.showDialog(project,
                    "This image needs " + Math.ceilDiv(exporter.bytes(), 1L << 20) + " MiB for pixels alone.",
                    "Large Diagram", new String[]{"Scale to fit", "Full-size tiles (.zip)", "Cancel"},
                    1, Messages.getQuestionIcon());
            if (answer != 0 && answer != 1) return;
            choice = answer == 0 ? PngExporter.Mode.FIT : PngExporter.Mode.TILES;
        }
        File target = choice == PngExporter.Mode.TILES
                ? DiagramFiles.save(project, "Export Full-size PNG Tiles", getTitleName() + "-tiles", "zip")
                : DiagramFiles.save(project, "Export PNG", getTitleName(), "png");
        if (target == null) return;
        PngExporter.Mode selected = choice;
        ProgressManager.getInstance().runProcessWithProgressSynchronously(
                (ThrowableComputable<Void, IOException>) () -> {
                    exporter.save(target.toPath(), selected);
                    return null;
                }, "Exporting " + target.getName(), true, project);
    }

    private class ExportAction extends AnAction {
        public ExportAction() {
            super("Export Image", "Export image to file", SequenceLegacy151Icons.EXPORT_ICON);
        }

        public void actionPerformed(@NotNull AnActionEvent event) {
            try {
                exportImage();
            } catch (IOException | DiagramTooLargeException error) {
                Messages.showErrorDialog(project, Objects.toString(error.getMessage(), "Write failed"), "Cannot Export Image");
            }
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.EDT; }

        @Override
        public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setEnabled(_display.getDiagram().nonEmpty());
        }
    }

    public boolean loadDiagram(File file) {
        try {
            Model.Loaded loaded = ProgressManager.getInstance().runProcessWithProgressSynchronously(
                    (ThrowableComputable<Model.Loaded, IOException>) () -> Model.prepareLoad(file),
                    "Opening " + file.getName(), true, project);
            if (project != null && project.isDisposed()) return false;
            _display.install(loaded);
            _titleName = file.getName();
            snapshot = loaded.tree();
            summary.setText("Saved diagram • Navigation uses matching project sources. Regenerate from code to refresh.");
            summary.setToolTipText(null);
            summary.setVisible(true);
            return true;
        } catch (IOException error) {
            Messages.showErrorDialog(project, error.getMessage(), "Cannot Open Diagram");
            return false;
        }
    }

    private void saveText(File target, String text) throws IOException {
        ProgressManager.getInstance().runProcessWithProgressSynchronously(
                (ThrowableComputable<Void, IOException>) () -> {
                    SafeFiles.writeText(target.toPath(), text);
                    return null;
                }, "Saving " + target.getName(), true, project);
    }

    private class LoadAction extends AnAction {
        public LoadAction() {
            super("Open Diagram", "Open SequenceDiagram text (.sdt) file", SequenceLegacy151Icons.OPEN_ICON);
        }

        @Override
        public void actionPerformed(@NotNull AnActionEvent e) {
            File file = DiagramFiles.open(project);
            if (file != null) loadDiagram(file);
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.EDT; }

        @Override
        public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setEnabled(entry == null);
        }
    }

    private class SaveAsAction extends AnAction {

        public SaveAsAction() {
            super("Save As ...", "Export Diagram to file", SequenceLegacy151Icons.SAVE_ICON);
        }

        @Override
        public void actionPerformed(@NotNull AnActionEvent event) {
            try {
                File file = DiagramFiles.save(project, "Save Sequence Diagram", getTitleName(), "sdt");
                if (file == null) return;
                saveText(file, _model.getText().stripTrailing() + System.lineSeparator());
                _model.saved(file);
            } catch (IOException | DiagramTooLargeException error) {
                Messages.showErrorDialog(project, Objects.toString(error.getMessage(), "Write failed"), "Cannot Save Diagram");
            }
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.EDT; }

        @Override
        public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setEnabled(_display.getDiagram().nonEmpty());
        }
    }

    private class ExportPumlAction extends AnAction {

        public ExportPumlAction() {
            super("Export PlantUML ...", "Export Diagram to PlantUML file", SequenceLegacy151Icons.PUML_ICON);
        }

        @Override
        public void actionPerformed(@NotNull AnActionEvent event) {
            try {
                File file = DiagramFiles.save(project, "Export PlantUML", getTitleName(), "puml");
                if (file != null) saveText(file, generatePuml());
            } catch (IOException | DiagramTooLargeException error) {
                Messages.showErrorDialog(project, Objects.toString(error.getMessage(), "Write failed"), "Cannot Export PlantUML");
            }
        }

        @Override
        public @NotNull ActionUpdateThread getActionUpdateThread() { return ActionUpdateThread.EDT; }

        @Override
        public void update(@NotNull AnActionEvent e) {
            e.getPresentation().setEnabled(snapshot != null);
        }
    }


    private class GotoSourceAction extends AnAction {
        private final ScreenObject _screenObject;

        public GotoSourceAction(ScreenObject screenObject) {
            super("Go to Source");
            _screenObject = screenObject;
        }

        public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
            gotoSourceCode(_screenObject);
        }
    }

    private class RemoveClassAction extends AnAction {
        private final ObjectInfo _objectInfo;

        public RemoveClassAction(ObjectInfo objectInfo) {
            super("Remove Class '" + objectInfo.getName() + "'");
            _objectInfo = objectInfo;
        }

        public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
            var next = _sequenceParams.copy();
            next.exclude(new SingleClassFilter(_objectInfo.getFullName()));
            generate(next);
        }
    }

    private class RemoveMethodAction extends AnAction {
        private final MethodInfo _methodInfo;

        public RemoveMethodAction(MethodInfo methodInfo) {
            super("Remove Method '" + methodInfo.getRealName() + "()'");
            _methodInfo = methodInfo;
        }

        public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
            var next = _sequenceParams.copy();
            next.exclude(new SingleMethodFilter(
                    _methodInfo.getObjectInfo().getFullName(),
                    _methodInfo.getRealName(),
                    _methodInfo.getArgTypes()
            ));
            generate(next);

        }
    }

    private class ExpendInterfaceAction extends AnAction {
        private final String face;
        private final String impl;

        public ExpendInterfaceAction(String face, String impl) {
            super(impl);
            this.face = face;
            this.impl = impl;
        }

        @Override
        public void actionPerformed(@NotNull AnActionEvent anActionEvent) {
            var next = _sequenceParams.copy();
            next.getInterfaceImplFilter().put(
                    face,
                    new ImplementClassFilter(impl)
            );
            generate(next);
        }
    }

    private class SequenceListenerImpl implements SequenceListener {

        public void selectedScreenObject(ScreenObject screenObject) {
            gotoSourceCode(screenObject);
        }

        public void displayMenuForScreenObject(ScreenObject screenObject, int x, int y) {
            DefaultActionGroup actionGroup = new DefaultActionGroup("SequencePopup", true);
            actionGroup.add(new GotoSourceAction(screenObject));
            if (entry == null) {
                if (project == null) return;
                // Historical diagrams have no entry point from which to regenerate.
            } else if (screenObject instanceof DisplayObject) {
                DisplayObject displayObject = (DisplayObject) screenObject;
                if (displayObject.getObjectInfo().hasAttribute(Info.INTERFACE_ATTRIBUTE)) {
                    String className = displayObject.getObjectInfo().getFullName();
                    List<String> impls = readDiagram(() -> navigable.findImplementations(className));
                    actionGroup.addSeparator();
                    for (String impl : impls == null ? List.<String>of() : impls) {
                        if (impl == null) continue;
                        actionGroup.add(new ExpendInterfaceAction(className, impl));
                    }
                    actionGroup.addSeparator();
                }
                actionGroup.add(new RemoveClassAction(displayObject.getObjectInfo()));
            } else if (screenObject instanceof DisplayMethod) {
                DisplayMethod displayMethod = (DisplayMethod) screenObject;
                if (displayMethod.getObjectInfo().hasAttribute(Info.INTERFACE_ATTRIBUTE)) {

                    String className = displayMethod.getObjectInfo().getFullName();
                    String methodName = displayMethod.getMethodInfo().getRealName();
                    List<String> argTypes = displayMethod.getMethodInfo().getArgTypes();
                    List<String> impls = readDiagram(() -> navigable.findImplementations(className, methodName, argTypes));

                    actionGroup.addSeparator();
                    for (String impl : impls == null ? List.<String>of() : impls) {
                        if (impl == null) continue;
                        actionGroup.add(new ExpendInterfaceAction(className, impl));
                    }
                    actionGroup.addSeparator();

                }
                actionGroup.add(new RemoveMethodAction(displayMethod.getMethodInfo()));
            } else if (screenObject instanceof DisplayLink) {
                DisplayLink displayLink = (DisplayLink) screenObject;
                if (!displayLink.isReturnLink())
                    actionGroup.add(new RemoveMethodAction(displayLink.getLink().getMethodInfo()));
            }
            ActionPopupMenu actionPopupMenu = ActionManager.getInstance().
                    createActionPopupMenu("SequenceDiagram.Popup", actionGroup);
            Component invoker = screenObject instanceof DisplayObject ? _display.getHeader() : _display;
            actionPopupMenu.getComponent().show(invoker, x, y);
        }
    }

    private static class MyScrollBar extends JBScrollBar {
        public MyScrollBar(int orientation) {
            super(orientation);
        }

        @Override
        public void updateUI() {
            setUI(MyButtonlessScrollBarUI.createNormal());
        }


    }

    private static class MyButton extends JButton {

        public MyButton(Icon icon) {
            super(icon);
            init();
        }

        private void init() {
            setUI(new BasicButtonUI());
            setBackground(UIUtil.getLabelBackground());
            setBorder(BorderFactory.createEmptyBorder());
            setBorderPainted(false);
            setFocusable(false);
            setRequestFocusEnabled(false);
        }

        @Override
        public void updateUI() {
            init();
        }
    }

}
