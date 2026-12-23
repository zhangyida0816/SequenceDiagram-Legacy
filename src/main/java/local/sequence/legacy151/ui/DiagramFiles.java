package local.sequence.legacy151.ui;

import com.intellij.openapi.fileChooser.FileChooser;
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory;
import com.intellij.openapi.fileChooser.FileChooserFactory;
import com.intellij.openapi.fileChooser.FileSaverDescriptor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.io.FileUtil;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Locale;

/** Use the IDE's modal event handling for every file operation on the tool window. */
public final class DiagramFiles {
    private DiagramFiles() {}

    public static @Nullable File open(Project project) {
        if (project == null || project.isDisposed()) return null;
        var descriptor = FileChooserDescriptorFactory.createSingleFileDescriptor("sdt")
                .withTitle("Open Sequence Diagram");
        var chosen = FileChooser.chooseFile(descriptor, project, null);
        if (chosen == null || project.isDisposed() || !chosen.isInLocalFileSystem()) return null;
        return chosen.toNioPath().toFile();
    }

    public static @Nullable File save(Project project, String title, String name, String extension) {
        if (project == null || project.isDisposed()) return null;
        var descriptor = new FileSaverDescriptor(title, "", extension);
        var dialog = FileChooserFactory.getInstance().createSaveFileDialog(descriptor, project);
        var selection = dialog.save(FileUtil.sanitizeFileName(name.replace('.', '_')) + "." + extension);
        if (selection == null || project.isDisposed()) return null;
        File selected = selection.getFile();
        // The platform prompts for an existing selection. If the dialog did not
        // add the requested extension, check the adjusted path separately.
        if (selected.getName().toLowerCase(Locale.ROOT).endsWith("." + extension)) return selected;
        File target = new File(selected.getParentFile(), selected.getName() + "." + extension);
        if (target.exists() && Messages.showYesNoDialog(project, "Replace " + target.getName() + "?",
                "Confirm Overwrite", Messages.getQuestionIcon()) != Messages.YES) return null;
        return target;
    }
}
