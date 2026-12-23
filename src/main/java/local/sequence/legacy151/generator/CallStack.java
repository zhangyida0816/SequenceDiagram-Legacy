// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.psi.*;
import com.intellij.openapi.progress.ProgressManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CallStack {
    private final MethodDescription _method;
    private final CallStack root;
    private int nodes;
    private SmartPsiElementPointer<PsiElement> source;
    private SmartPsiElementPointer<PsiElement> declaration;

    void rememberDeclaration(PsiElement method) {
        declaration = SmartPointerManager.getInstance(method.getProject()).createSmartPsiElementPointer(method);
    }

    void remember(PsiElement site) {
        source = SmartPointerManager.getInstance(site.getProject()).createSmartPsiElementPointer(site);
    }

    public PsiElement sourceAt(String numbering) {
        CallStack call = callAt(numbering);
        return call == null || call.source == null ? null : call.source.getElement();
    }

    public PsiElement declarationAt(String numbering) {
        CallStack call = callAt(numbering);
        return call == null || call.declaration == null ? null : call.declaration.getElement();
    }

    private CallStack callAt(String numbering) {
        CallStack current = this;
        String[] steps = numbering.split("[.]");
        for (int i = 1; i < steps.length; i++) {
            int index = Integer.parseInt(steps[i]) - 1;
            if (index < 0 || index >= current._calls.size()) return null;
            current = current._calls.get(index);
        }
        return current;
    }
    private CallStack _parent;
    private final List<CallStack> _calls = new ArrayList<>();

    public CallStack(MethodDescription method) {
        this(method, null);
    }

    public CallStack(MethodDescription method, CallStack parent) {
        _method = method;
        _parent = parent;
        root = parent == null ? this : parent.root;
        if ((++root.nodes & 255) == 0) DiagramTooLargeException.checkHeadroom(root.nodes);
    }

    public CallStack methodCall(MethodDescription method) {
        CallStack callStack = new CallStack(method, this);
        _calls.add(callStack);
        return callStack;
    }

    void removePreview() {
        if (_parent != null) _parent._calls.remove(this);
    }

    public CallStack merge(CallStack callStack) {
        if (callStack.root != root) {
            root.nodes = Math.addExact(root.nodes, callStack.root.nodes);
            if (root.nodes >= 256) DiagramTooLargeException.checkHeadroom(root.nodes);
        }
        callStack.setParent(this);
        _calls.add(callStack);
        return this;
    }

    private void setParent(CallStack callStack) {
        this._parent = callStack;
    }

    public boolean isRecursive(MethodDescription method) {
        CallStack current = this;
        while(current != null) {
            if(current._method.equals(method))
                return true;
            current = current._parent;
        }
        return false;
    }

    public String generateSequence() {
        StringBuffer buffer = new StringBuffer();
        generate(buffer);
        return buffer.toString();
    }

    public MethodDescription getMethod() {
        return _method;
    }

    private void generate(StringBuffer buffer) {
        ProgressManager.checkCanceled();
        buffer.append('(').append(_method.toJson()).append(' ');
        for(Iterator<CallStack> iterator = _calls.iterator(); iterator.hasNext();) {
            CallStack callStack = iterator.next();
            callStack.generate(buffer);
            if(iterator.hasNext()) {
                buffer.append(' ');
            }
        }
        buffer.append(')');
    }

    public String generateText() {
        StringBuffer buffer = new StringBuffer();
        int deep = 0;
        generateFormatStr(buffer, deep);
        return buffer.toString();
    }

    private void generateFormatStr(StringBuffer buffer, int deep) {
        for (int i = 0; i< deep; i ++) {
            buffer.append("    ");
        }
        buffer.append(_method.toJson()).append('\n');
        for (CallStack callStack : _calls) {
            callStack.generateFormatStr(buffer, deep + 1);
        }
    }

    private void collectNames(Map<String, String> names) {
        ProgressManager.checkCanceled();
        ClassDescription type = _method.getClassDescription();
        names.putIfAbsent(type.getClassName(), type.getClassShortName());
        for (var child : _calls) child.collectNames(names);
    }

    public String generatePuml() {
        StringBuffer buffer = new StringBuffer();
        buffer.append("@startuml").append('\n');
        buffer.append("participant Actor").append('\n');
        Map<String, String> names = new java.util.LinkedHashMap<>();
        collectNames(names);
        Set<String> used = new java.util.HashSet<>(names.values());
        Set<String> seen = new java.util.HashSet<>(Set.of("Actor"));
        Set<String> repeated = new java.util.HashSet<>();
        for (String name : names.values()) if (!seen.add(name)) repeated.add(name);
        int id = 0;
        for (var entry : names.entrySet()) {
            if (!repeated.contains(entry.getValue()) && entry.getValue().matches("[A-Za-z_][A-Za-z_0-9]*")) continue;
            String alias;
            do { alias = "SeqParticipant" + ++id; } while (!used.add(alias));
            entry.setValue(alias);
            buffer.append("participant \"").append(entry.getKey().replace("\"", "<U+0022>"))
                    .append("\" as ").append(alias).append('\n');
        }
        String classA = names.get(_method.getClassDescription().getClassName());
        String method = _method.getMethodName();
        buffer.append("Actor").append(" -> ").append(classA).append(" : ").append(method).append('\n');
        buffer.append("activate ").append(classA).append('\n');
        generatePumlStr(buffer, names);
        buffer.append("return").append('\n');
        buffer.append("@enduml");
        return buffer.toString();
    }

    private void generatePumlStr(StringBuffer buffer, Map<String, String> names) {
        ProgressManager.checkCanceled();
        String classA = names.get(_method.getClassDescription().getClassName());

        for (CallStack callStack : _calls) {
            String classB = names.get(callStack.getMethod().getClassDescription().getClassName());
            String method = callStack.getMethod().getMethodName();
            buffer.append(classA).append(" -> ").append(classB).append(" : ").append(method).append('\n');
            buffer.append("activate ").append(classB).append('\n');
            callStack.generatePumlStr(buffer, names);
            buffer.append(classB).append(" --> ").append(classA).append('\n');
            buffer.append("deactivate ").append(classB).append('\n');
        }

    }

}
