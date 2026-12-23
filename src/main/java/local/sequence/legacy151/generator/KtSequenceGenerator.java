// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiMethod;
import local.sequence.legacy151.Constants;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.kotlin.descriptors.CallableDescriptor;
import org.jetbrains.kotlin.idea.caches.resolve.ResolutionUtils;
import org.jetbrains.kotlin.psi.*;
import org.jetbrains.kotlin.resolve.DescriptorToSourceUtils;
import org.jetbrains.kotlin.resolve.calls.model.ResolvedCall;
import org.jetbrains.kotlin.resolve.lazy.BodyResolveMode;

import java.util.ArrayList;
import java.util.List;

public class KtSequenceGenerator extends KtVisitorVoid implements IGenerator {
    private final java.util.Set<PsiElement> executing = new java.util.HashSet<>();
    private final SequenceParams params;
    private CallStack topStack;
    private CallStack currentStack;
    private int depth;

    public KtSequenceGenerator(SequenceParams params) { this.params = params; }

    @Override
    public CallStack generate(PsiElement element) {
        trace(element, element, null);
        return topStack;
    }

    @Override
    public void visitKtElement(@NotNull KtElement element) {
        element.acceptChildren(this);
    }

    // Declarations are visited when the corresponding call resolves. A local
    // class definition alone never runs its constructor or member methods.
    @Override public void visitClass(@NotNull KtClass type) {}
    @Override public void visitObjectDeclaration(@NotNull KtObjectDeclaration type) {}

    @Override
    public void visitNamedFunction(@NotNull KtNamedFunction function) {
        if (function.getName() == null) trace(function, function, null);
    }

    @Override
    public void visitCallExpression(@NotNull KtCallExpression expression) {
        com.intellij.openapi.progress.ProgressManager.checkCanceled();
        expression.acceptChildren(this);
        var resolved = ResolutionUtils.resolveToCall(expression, BodyResolveMode.PARTIAL);
        if (resolved == null) return;
        var target = DescriptorToSourceUtils.descriptorToDeclaration(resolved.getCandidateDescriptor());
        trace(target, expression, resolved);
    }

    private void trace(PsiElement target, PsiElement site, ResolvedCall<? extends CallableDescriptor> resolved) {
        if (target == null) return;
        boolean root = topStack == null;
        if (!root && target instanceof PsiMethod java && !params.getMethodFilter().allow(java)) return;
        // Names and signatures alone cannot distinguish nested local functions.
        if (params.isNotAllowRecursion() && executing.contains(target)) return;
        if (target instanceof PsiMethod java) {
            var javaCall = new SequenceGenerator(params).generateAtDepth(java, depth);
            javaCall.remember(site);
            if (root) topStack = javaCall;
            else currentStack.merge(javaCall);
            return;
        }
        MethodDescription method = createMethod(target);
        if (method == null) return;
        if (!root && target instanceof KtDeclaration declaration
                && !params.getMethodFilter().allowKotlin(declaration, method)) return;
        var previous = currentStack;
        if (root) currentStack = topStack = new CallStack(method);
        else currentStack = currentStack.methodCall(method);
        currentStack.remember(site);
        currentStack.rememberDeclaration(target);
        boolean added = executing.add(target);
        depth++;
        try {
            if (depth > params.getMaxDepth()) return;
            if (target instanceof KtFunction function) {
                if (resolved != null) visitDefaults(function, resolved);
                if (function instanceof KtPrimaryConstructor constructor)
                    visitInitializers(constructor.getContainingClassOrObject());
                var body = function.getBodyExpression();
                if (body != null) body.accept(this);
            } else if (target instanceof KtClass type) visitInitializers(type);
        } finally {
            depth--;
            currentStack = previous;
            if (added) executing.remove(target);
        }
    }

    private void visitDefaults(KtFunction function, ResolvedCall<? extends CallableDescriptor> call) {
        var parameters = function.getValueParameters();
        for (var item : call.getValueArguments().entrySet()) {
            if (!(item.getValue() instanceof org.jetbrains.kotlin.resolve.calls.model.DefaultValueArgument)) continue;
            int n = item.getKey().getIndex();
            if (n < 0 || n >= parameters.size()) continue;
            var value = parameters.get(n).getDefaultValue();
            if (value != null) value.accept(this);
        }
    }

    private void visitInitializers(KtClassOrObject type) {
        for (KtDeclaration member : type.getDeclarations()) {
            if (member instanceof KtProperty property && property.getInitializer() != null)
                property.getInitializer().accept(this);
            else if (member instanceof KtAnonymousInitializer init && init.getBody() != null)
                init.getBody().accept(this);
        }
    }

    private MethodDescription createMethod(PsiElement element) {
        if (element instanceof PsiMethod java) return new SequenceGenerator(params).createMethod(java);
        if (element instanceof KtClass type) return createMethod(type);
        if (element instanceof KtNamedFunction function) return createMethod(function);
        if (element instanceof KtPrimaryConstructor ctor) return createMethod(ctor);
        if (element instanceof KtSecondaryConstructor ctor) return createMethod(ctor);
        return null;
    }

    private MethodDescription createMethod(KtNamedFunction function) {
        ParamPair paramPair = extractParameters(function.getValueParameters());
        ClassDescription classDescription;
        if (function.isTopLevel()) {
            var file = function.getContainingKtFile();
            String filename = file.getName().replace(".kt", "_kt");
            String pkg = file.getPackageFqName().asString();
            classDescription = ClassDescription.getFileNameAsClass(pkg.isEmpty() ? filename : pkg + "." + filename);
        } else if (function.isLocal()) {
            classDescription = new ClassDescription(function.getContainingKtFile().getName()
                    + ".Local_" + function.getTextOffset(), new ArrayList<>());
        } else {
            if (function.getFqName() != null) {
                String className = function.getFqName().parent().asString();
                classDescription = new ClassDescription(className, new ArrayList<>());
            } else {
                classDescription = new ClassDescription(function.getContainingKtFile().getName()
                    + ".Local_" + function.getTextOffset(), new ArrayList<>());
            }
        }
        List<String> attributes = createAttributes(function.getModifierList());
        String returnType = "Unit";
        if (function.hasDeclaredReturnType()) {
            returnType = getType(function.getTypeReference());
        }

        return MethodDescription.createMethodDescription(
                classDescription,
                attributes, function.getName() == null ? "anonymous_" + function.getTextOffset() : function.getName(), returnType,
                paramPair.argNames, paramPair.argTypes
        );
    }

    private MethodDescription createMethod(KtSecondaryConstructor constructor) {
        ParamPair paramPair = extractParameters(constructor.getValueParameters());
        ClassDescription classDescription = classDescription(constructor.getContainingClassOrObject());

        List<String> attributes = createAttributes(constructor.getModifierList());
        String returnType = classDescription.getClassName();

        return MethodDescription.createMethodDescription(
                classDescription,
                attributes, Constants.CONSTRUCTOR_METHOD_NAME, returnType,
                paramPair.argNames, paramPair.argTypes
        );
    }

    private MethodDescription createMethod(KtPrimaryConstructor constructor) {
        ParamPair paramPair = extractParameters(constructor.getValueParameters());
        ClassDescription classDescription = classDescription(constructor.getContainingClassOrObject());

        List<String> attributes = createAttributes(constructor.getModifierList());
        String returnType = classDescription.getClassName();

        return MethodDescription.createMethodDescription(
                classDescription,
                attributes, Constants.CONSTRUCTOR_METHOD_NAME, returnType,
                paramPair.argNames, paramPair.argTypes
        );
    }

    private ClassDescription classDescription(KtClassOrObject type) {
        return new ClassDescription(type.getFqName() == null ? type.getName() : type.getFqName().asString(),
                new ArrayList<>());
    }

    private MethodDescription createMethod(KtClass ktClass) {
        ClassDescription classDescription = classDescription(ktClass);
        List<String> attributes = createAttributes(ktClass.getModifierList());
        String returnType = ktClass.getName();

        return MethodDescription.createMethodDescription(
                classDescription,
                attributes, Constants.CONSTRUCTOR_METHOD_NAME, returnType,
                new ArrayList<>(), new ArrayList<>()
        );
    }

    private List<String> createAttributes(KtModifierList modifierList) {

        return new ArrayList<>();
    }

    private ParamPair extractParameters(List<KtParameter> parameters) {
        List<String> argNames = new ArrayList<>();
        List<String> argTypes = new ArrayList<>();
        for (KtParameter parameter : parameters) {
            argNames.add(java.util.Objects.toString(parameter.getName(), "_"));
            argTypes.add(getType(parameter.getTypeReference()));
        }
        return new ParamPair(argNames, argTypes);
    }

    /**
     * Get Type reference string.
     *
     * @param typeReference KtTypeReference
     * @return String
     */
    private String getType(@Nullable KtTypeReference typeReference) {
        if (typeReference == null) {
            return "Unit";
        }

        KtTypeElement typeElement = typeReference.getTypeElement();

        if (typeElement instanceof KtNullableType) {
            typeElement = ((KtNullableType) typeElement).getInnerType();
        }

        if (typeElement instanceof KtUserType) {
            return java.util.Objects.toString(((KtUserType) typeElement).getReferencedName(), "?");
        }

        return "Unit";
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
