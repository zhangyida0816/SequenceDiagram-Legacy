// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.ui;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.util.ui.JBUI;
import local.sequence.legacy151.config.SequenceParamsState;

import javax.swing.*;
import java.awt.*;

public class OptionsUI {

    public static class DialogPanel extends JPanel {
        private final JSpinner jSpinner;
        private final JCheckBox jCheckBoxPFO;
        private final JComboBox<String> accessors;
        private final JCheckBox jCheckBoxNPM;
        private final JCheckBox jCheckBoxNC;
        private final JCheckBox jCheckBoxSI;

        public DialogPanel() {
            super(new GridBagLayout());
            final SequenceParamsState state = SequenceParamsState.getInstance();
            setBorder(BorderFactory.createTitledBorder("Options"));
            GridBagConstraints gc = new GridBagConstraints();
            gc.gridx = 0;
            gc.gridy = 0;
            gc.insets = JBUI.insets(5);
            gc.anchor = GridBagConstraints.WEST;
            JLabel jLabel = new JLabel("Call depth:");
            add(jLabel, gc);

            gc.gridx = 1;
            gc.anchor = GridBagConstraints.CENTER;
            jSpinner = new JSpinner(new SpinnerNumberModel(SequenceParamsState.clampDepth(state.callDepth), 1, 10, 1));
            jLabel.setLabelFor(jSpinner);
            add(jSpinner, gc);

            gc.gridx = 0;
            gc.gridy = 1;
            gc.anchor = GridBagConstraints.WEST;
            gc.gridwidth = 2;
            gc.insets = JBUI.emptyInsets();
            jCheckBoxPFO = new JCheckBox("Display only project classes", state.projectClassesOnly);
            add(jCheckBoxPFO, gc);

            gc.gridx = 0;
            gc.gridy = 2;
            gc.anchor = GridBagConstraints.WEST;
            gc.gridwidth = 2;
            gc.insets = JBUI.emptyInsets();
            accessors = new JComboBox<>(new String[]{"Show all getters/setters",
                    "Skip simple field access only", "Skip all getters/setters (legacy)"});
            accessors.setSelectedIndex(!state.noGetterSetters ? 0 : state.simpleAccessorsOnly ? 1 : 2);
            add(accessors, gc);

            gc.gridx = 0;
            gc.gridy = 3;
            gc.anchor = GridBagConstraints.WEST;
            gc.gridwidth = 2;
            gc.insets = JBUI.emptyInsets();
            jCheckBoxSI = new JCheckBox("Smart interface (experimental)", state.smartInterface);
            add(jCheckBoxSI, gc);

            gc.gridx = 2;
            gc.gridy = 1;
            gc.anchor = GridBagConstraints.WEST;
            gc.gridwidth = 2;
            gc.insets = JBUI.emptyInsets();
            jCheckBoxNPM = new JCheckBox("Skip private methods", state.noPrivateMethods);
            add(jCheckBoxNPM, gc);

            gc.gridx = 2;
            gc.gridy = 2;
            gc.anchor = GridBagConstraints.WEST;
            gc.gridwidth = 2;
            gc.insets = JBUI.emptyInsets();
            jCheckBoxNC = new JCheckBox("Skip constructors", state.noConstructors);
            add(jCheckBoxNC, gc);
        }
    }

    public static class OptionsDialogWrapper extends DialogWrapper {
        private final DialogPanel dialogPanel = new DialogPanel();

        public OptionsDialogWrapper(Project project) {
            super(project, false);
            setResizable(false);
            setTitle("Sequence Diagram Options");
            init();
        }

        protected JComponent createCenterPanel() {
            return dialogPanel;
        }

        public JComponent getPreferredFocusedComponent() {
            return dialogPanel.jSpinner;
        }

        public int getCallStackDepth() {
            return (Integer) dialogPanel.jSpinner.getValue();
        }

        public boolean isProjectClassesOnly() {
            return dialogPanel.jCheckBoxPFO.isSelected();
        }

        public boolean isNoGetterSetters() {
            return dialogPanel.accessors.getSelectedIndex() != 0;
        }

        public boolean simpleAccessorsOnly() {
            return dialogPanel.accessors.getSelectedIndex() == 1;
        }

        public boolean isNoPrivateMethods() {
            return dialogPanel.jCheckBoxNPM.isSelected();
        }

        public boolean isNoConstructors() {
            return dialogPanel.jCheckBoxNC.isSelected();
        }

        public boolean isSmartInterface() {
            return dialogPanel.jCheckBoxSI.isSelected();
        }
    }

}
