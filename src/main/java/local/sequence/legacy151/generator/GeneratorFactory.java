// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.lang.Language;
import com.intellij.lang.java.JavaLanguage;

public class GeneratorFactory {

    public static IGenerator createGenerator(Language language, SequenceParams params) {
        if (!language.is(JavaLanguage.INSTANCE)) {
            throw new IllegalArgumentException("Only Java source is supported in this compatibility build");
        }
        return new SequenceGenerator(params);
    }
}
