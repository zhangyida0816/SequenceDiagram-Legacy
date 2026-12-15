// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.config;

import com.intellij.util.xmlb.annotations.OptionTag;
import com.intellij.util.xmlb.annotations.Tag;

import java.awt.*;
import java.util.function.Predicate;
import java.util.regex.Pattern;

@Tag("colorMapEntry")
public class ColorMapEntry {
    private String regex;
    @OptionTag(converter = ColorConverter.class)
    private Color color;

    public ColorMapEntry() {}

    public ColorMapEntry(String regex, Color color) {
        this.regex = regex;
        this.color = color;
    }

    public String getRegex() {
        return regex;
    }

    public void setRegex(String regex) {
        matcher = null; // invalidate
        this.regex = regex;
    }

    public Color getColor() {
        return color;
    }

    public void setColor(Color color) {
        this.color = color;
    }

    private Predicate<String> matcher;

    public boolean matches(String fullName) {
        if (fullName == null || regex == null || regex.isBlank() || color == null) return false;
        if (matcher == null) {
            // Class/package glob: '*' is the only metacharacter (including for nested $ names).
            String pattern = java.util.Arrays.stream(regex.split("\\*+", -1))
                    .map(Pattern::quote).collect(java.util.stream.Collectors.joining(".*"));
            matcher = Pattern.compile(pattern).asMatchPredicate();
        }
        return matcher.test(fullName);
    }
}
