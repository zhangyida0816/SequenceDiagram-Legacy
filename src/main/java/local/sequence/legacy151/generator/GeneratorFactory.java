// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.generator;

import com.intellij.lang.Language;
import org.jetbrains.kotlin.idea.KotlinLanguage;

public class GeneratorFactory {

    public static IGenerator createGenerator(Language language, SequenceParams params) {
        if (language.is(KotlinLanguage.INSTANCE)) {
            return new KtSequenceGenerator(params);
        }
        return  new SequenceGenerator(params);
    }
}
