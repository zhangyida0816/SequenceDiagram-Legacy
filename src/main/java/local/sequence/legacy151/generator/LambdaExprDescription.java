// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import local.sequence.legacy151.Constants;

import java.util.ArrayList;
import java.util.List;

/**
 * &copy; fanhuagang@gmail.com
 * Created by van on 2020/3/22.
 */
public class LambdaExprDescription extends MethodDescription {
    private final String _enclosedMethodName;
    private final List<String> _enclosedMethodArgTypes;

    private final int sourceOffset;

    public LambdaExprDescription(MethodDescription methodDescription, String returnType, List<String> argNames, List<String> argTypes, int sourceOffset) {
        super(methodDescription.getClassDescription(), new ArrayList<>(), Constants.Lambda_Invoke,returnType, argNames, argTypes);
        this.sourceOffset = sourceOffset;
        this._enclosedMethodName = methodDescription.getMethodName();
        this._enclosedMethodArgTypes = methodDescription.getArgTypes();
    }

    @Override public boolean equals(Object other) {
        return super.equals(other) && sourceOffset == ((LambdaExprDescription)other).sourceOffset
                && _enclosedMethodName.equals(((LambdaExprDescription)other)._enclosedMethodName)
                && _enclosedMethodArgTypes.equals(((LambdaExprDescription)other)._enclosedMethodArgTypes);
    }

    @Override public int hashCode() {
        return java.util.Objects.hash(super.hashCode(), _enclosedMethodName, _enclosedMethodArgTypes, sourceOffset);
    }

    public String getEnclosedMethodName() {
        return _enclosedMethodName;
    }

    public List<String> getEnclosedMethodArgTypes() {
        return _enclosedMethodArgTypes;
    }
}
