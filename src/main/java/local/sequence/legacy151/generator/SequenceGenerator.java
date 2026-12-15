// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.psi.*;
import com.intellij.psi.search.searches.DefinitionsScopedSearch;
import com.intellij.openapi.progress.ProgressManager;
import local.sequence.legacy151.generator.filters.MethodFilter;
import local.sequence.legacy151.diagram.Info;
import local.sequence.legacy151.util.MyPsiUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class SequenceGenerator extends JavaElementVisitor implements IGenerator {
    private CallStack topStack;
    private CallStack currentStack;
    private int depth;
    private final SequenceParams params;
    private final AnalysisStats stats = new AnalysisStats();
    private final ReceiverResolver receivers = new ReceiverResolver();

    public SequenceGenerator(SequenceParams params) {
        this.params = params;
    }

    public AnalysisStats stats() { return stats; }

    @Override
    public CallStack generate(PsiElement element) {
        return generate((PsiMethod) element);
    }

    public CallStack generate(PsiMethod method) {
        expand(method, null, false);
        return topStack;
    }

    // Only a call expression spends a depth level. Entering an implementation
    // or a callback must restore the caller even on cancellation or early exit.
    private void expand(PsiMethod method, PsiCallExpression site, boolean implementation) {
        ProgressManager.checkCanceled();
        CallStack parent = currentStack;
        try {
            if (!enter(createMethod(method), site == null ? method : site)) return;
            method.acceptChildren(this);
            PsiClass owner = method.getContainingClass();
            if (!implementation && MyPsiUtil.isAbstract(owner) && !method.isConstructor()
                    && !method.hasModifierProperty(PsiModifier.STATIC)) {
                followImplementations(method, owner, site);
            }
        } finally {
            currentStack = parent;
        }
    }

    private void followImplementations(PsiMethod method, PsiClass owner, PsiCallExpression site) {
        stats.interfaces++;
        MethodFilter manual = params.getInterfaceImplFilter().get(owner.getQualifiedName());
        PsiClass target = manual == null ? receivers.resolve(site, params.isSmartInterface()) : null;
        List<PsiMethod> choices = new ArrayList<>();
        for (PsiElement element : DefinitionsScopedSearch.search(method)) {
            ProgressManager.checkCanceled();
            if (!(element instanceof PsiMethod candidate) || candidate.hasModifierProperty(PsiModifier.ABSTRACT)) continue;
            if (manual != null && !manual.allow(candidate)) continue;
            choices.add(candidate);
        }
        if (manual == null && target != null) {
            PsiMethod actual = target.findMethodBySignature(method, true);
            if (actual != null && !actual.hasModifierProperty(PsiModifier.ABSTRACT)
                    && !actual.isEquivalentTo(method)) {
                choices = List.of(actual);
            } else {
                choices.removeIf(m -> !target.isEquivalentTo(m.getContainingClass()));
            }
        }
        if (choices.isEmpty()) {
            stats.noMatch++;
            return;
        }
        if (choices.size() > 1 && manual == null) {
            stats.ambiguous++;
            return;
        }
        stats.resolved++;
        for (PsiMethod selected : choices) {
            if (allowed(selected)) expand(selected, null, true);
        }
    }

    @Override public void visitElement(PsiElement element) {
        element.acceptChildren(this);
    }

    @Override public void visitMethod(PsiMethod nested) {
        // Local and anonymous class declarations have their own scope.
        if (allowed(nested)) expand(nested, null, true);
    }

    @Override public void visitReferenceExpression(PsiReferenceExpression reference) {
        reference.acceptChildren(this);
    }

    @Override public void visitCallExpression(PsiCallExpression call) {
        ProgressManager.checkCanceled();
        // Visit qualifiers and arguments exactly once, before their enclosing call.
        call.acceptChildren(this);
        PsiMethod method = call.resolveMethod();
        if (method == null) {
            if (!(call instanceof PsiNewExpression n && n.getArrayDimensions().length > 0)) stats.unresolved++;
            return;
        }
        if (!allowed(method)) return;
        if (depth >= params.getMaxDepth() - 1) {
            stats.limit++;
            currentStack.methodCall(createMethod(method)).remember(call);
            stats.nodes++;
            return;
        }
        depth++;
        try {
            expand(method, call, false);
        } finally {
            depth--;
        }
    }

    private boolean allowed(PsiMethod method) {
        MethodFilter blocked = params.getMethodFilter().firstRejected(method);
        if (blocked == null) return true;
        stats.filtered(blocked);
        return false;
    }

    private boolean enter(MethodDescription method, PsiElement source) {
        if (currentStack == null) {
            currentStack = topStack = new CallStack(method);
        } else {
            if (params.isNotAllowRecursion() && currentStack.isRecursive(method)) {
                stats.cycles++;
                return false;
            }
            currentStack = currentStack.methodCall(method);
        }
        currentStack.remember(source);
        stats.nodes++;
        if ((stats.nodes & 63) == 0) {
            var indicator = ProgressManager.getInstance().getProgressIndicator();
            if (indicator != null) indicator.setText2("Analyzing call " + stats.nodes);
        }
        return true;
    }

    private MethodDescription createMethod(PsiMethod psiMethod) {

        ParamPair paramPair = extractParameters(psiMethod.getParameterList());

        PsiClass containingClass = psiMethod.getContainingClass();
        if (containingClass == null) {
            containingClass = (PsiClass) psiMethod.getParent().getContext();
        }

        Objects.requireNonNull(containingClass);

        List<String> attributes = createAttributes(psiMethod.getModifierList(), MyPsiUtil.isExternal(containingClass));
        if (psiMethod.isConstructor())
            return MethodDescription.createConstructorDescription(
                    createClassDescription(containingClass),
                    attributes, paramPair.argNames, paramPair.argTypes);

        PsiType returnType = psiMethod.getReturnType();
        Objects.requireNonNull(returnType);

        return MethodDescription.createMethodDescription(
                createClassDescription(containingClass),
                attributes, psiMethod.getName(), returnType.getCanonicalText(),
                paramPair.argNames, paramPair.argTypes);
    }

    private ParamPair extractParameters(PsiParameterList parameterList) {
        PsiParameter[] parameters = parameterList.getParameters();
        List<String> argNames = new ArrayList<>();
        List<String> argTypes = new ArrayList<>();
        for (PsiParameter parameter : parameters) {
            argNames.add(parameter.getName());
            PsiType psiType = parameter.getType();
            argTypes.add(psiType.getCanonicalText());
        }
        return new ParamPair(argNames, argTypes);
    }

    private ClassDescription createClassDescription(PsiClass psiClass) {
        return new ClassDescription(psiClass.getQualifiedName(),
                createAttributes(psiClass.getModifierList(), MyPsiUtil.isExternal(psiClass)));
    }

    private List<String> createAttributes(PsiModifierList psiModifierList, boolean external) {
        if (psiModifierList == null)
            return Collections.emptyList();

        List<String> attributes = new ArrayList<>();
        for (int i = 0; i < Info.RECOGNIZED_METHOD_ATTRIBUTES.length; i++) {
            String attribute = Info.RECOGNIZED_METHOD_ATTRIBUTES[i];
            if (psiModifierList.hasModifierProperty(attribute))
                attributes.add(attribute);
        }
        if (external)
            attributes.add(Info.EXTERNAL_ATTRIBUTE);
        if (MyPsiUtil.isInterface(psiModifierList))
            attributes.add(Info.INTERFACE_ATTRIBUTE);
        return attributes;
    }

    @Override public void visitLambdaExpression(PsiLambdaExpression expression) {
        CallStack parent = currentStack;
        try {
            if (enter(createMethod(expression), expression)) expression.acceptChildren(this);
        } finally {
            currentStack = parent;
        }
    }

    private MethodDescription createMethod(PsiLambdaExpression expression) {

        ParamPair paramPair = extractParameters(expression.getParameterList());

        String returnType;
        PsiType functionalInterfaceType = expression.getFunctionalInterfaceType();
        if (functionalInterfaceType == null) {
            returnType = null;
        } else {
            returnType = functionalInterfaceType.getCanonicalText();
        }

        PsiMethod psiMethod = MyPsiUtil.findEnclosedPsiMethod(expression);

        MethodDescription enclosedMethod = createMethod(psiMethod);

        return new LambdaExprDescription(enclosedMethod, returnType, paramPair.argNames, paramPair.argTypes,
                expression.getTextOffset());
    }

    private static class ParamPair {
        final List<String> argNames;
        final List<String> argTypes;

        public ParamPair(List<String> argNames, List<String> argTypes) {
            this.argNames = argNames;
            this.argTypes = argTypes;
        }
    }
}
