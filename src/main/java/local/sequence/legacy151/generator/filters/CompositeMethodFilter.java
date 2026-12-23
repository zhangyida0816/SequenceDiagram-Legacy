// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator.filters;

import com.intellij.psi.PsiMethod;
import local.sequence.legacy151.generator.MethodDescription;
import local.sequence.legacy151.util.MyPsiUtil;
import org.jetbrains.kotlin.lexer.KtTokens;
import org.jetbrains.kotlin.psi.KtClass;
import org.jetbrains.kotlin.psi.KtConstructor;
import org.jetbrains.kotlin.psi.KtDeclaration;

import java.util.ArrayList;
import java.util.List;

public class CompositeMethodFilter implements MethodFilter {
    private List<MethodFilter> _filters = new ArrayList<>();

    public void copyFrom(CompositeMethodFilter other) { _filters.addAll(other._filters); }

    public void addFilter(MethodFilter filter) {
        _filters.add(filter);
    }

    public void removeFilter(MethodFilter filter) {
        _filters.remove(filter);
    }

    public MethodFilter firstRejected(PsiMethod method) {
        return firstRejectedExcept(method, null);
    }

    public MethodFilter firstRejectedExcept(PsiMethod method, MethodFilter ignored) {
        for (MethodFilter filter : _filters) if (filter != ignored && !filter.allow(method)) return filter;
        return null;
    }

    public boolean allowKotlin(KtDeclaration declaration, MethodDescription method) {
        boolean constructor = declaration instanceof KtConstructor<?> || declaration instanceof KtClass;
        var owner = method.getClassDescription();
        String methodName = constructor ? owner.getClassShortName() : method.getMethodName();
        for (MethodFilter filter : _filters) {
            if (constructor && filter instanceof NoConstructorsFilter f && f.isNoConstructors()) return false;
            if (filter instanceof NoPrivateMethodsFilter f && f.isNoPrivateMethods()
                    && declaration.hasModifier(KtTokens.PRIVATE_KEYWORD)) return false;
            if (filter instanceof ProjectOnlyFilter f && f.isProjectClasssesOnly()
                    && MyPsiUtil.isExternal(declaration)) return false;
            if (filter instanceof PackageFilter f
                    && !f.allowsPackage(declaration.getContainingKtFile().getPackageFqName().asString())) return false;
            if (filter instanceof SingleClassFilter f && !f.allowsClass(owner.getClassName())) return false;
            if (filter instanceof SingleMethodFilter f
                    && !f.allowsMethod(owner.getClassName(), methodName, method.getArgTypes())) return false;
        }
        return true;
    }

    @Override public boolean allow(PsiMethod method) {
        return firstRejected(method) == null;
    }
}
