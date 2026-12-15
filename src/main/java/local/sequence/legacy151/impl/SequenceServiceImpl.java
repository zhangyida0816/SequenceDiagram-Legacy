// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.impl;

import com.intellij.lang.java.JavaLanguage;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowManager;
import com.intellij.psi.PsiElement;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentManager;
import local.sequence.legacy151.SequenceNavigable;
import local.sequence.legacy151.SequencePanel;
import local.sequence.legacy151.SequenceService;
import local.sequence.legacy151.generator.SequenceParams;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.kotlin.idea.KotlinLanguage;

/**
 * &copy; fanhuagang@gmail.com
 * Created by van on 2020/2/23.
 */
public class SequenceServiceImpl implements SequenceService {
//    private static final Icon S_ICON = SequenceLegacy151Icons.SEQUENCE_ICON_13;

    private final Project _project;
    private final ToolWindow _toolWindow;

    public SequenceServiceImpl(Project project) {

        _project = project;
        _toolWindow = ToolWindowManager.getInstance(_project).getToolWindow(PLUGIN_NAME);

    }

    @Override
    public void showSequence(@NotNull SequenceParams params, @NotNull PsiElement psiElement) {

        SequenceNavigable navigable = new EmptySequenceNavigable();

        if (psiElement.getLanguage().is(JavaLanguage.INSTANCE)) {
            navigable = new JavaSequenceNavigable(_project);
        } else if (psiElement.getLanguage().is(KotlinLanguage.INSTANCE)) {
            navigable = new KotlinSequenceNavigable(_project);
        }

        final SequencePanel sequencePanel = new SequencePanel(navigable, psiElement, params);
        Runnable postAction = () -> {
            sequencePanel.generate();
            addSequencePanel(sequencePanel);
        };
        if (_toolWindow.isActive())
            _toolWindow.show(postAction);
        else
            _toolWindow.activate(postAction);
    }

    private void addSequencePanel(final SequencePanel sequencePanel) {
        ContentManager contentManager = _toolWindow.getContentManager();
        final Content content =  contentManager.getFactory().createContent(sequencePanel, sequencePanel.getTitleName(), false);
        contentManager.addContent(content);
        contentManager.setSelectedContent(content);
    }

}
