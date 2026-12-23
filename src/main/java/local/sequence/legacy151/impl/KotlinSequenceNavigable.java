// Modified for the unofficial 1.5.1 port to IntelliJ IDEA 2024.2.1.
package local.sequence.legacy151.impl;

import com.intellij.openapi.project.Project;

// Live Kotlin diagrams carry a smart pointer for each call. Java targets
// and the fallback for saved Java diagrams share the same editor support.
public final class KotlinSequenceNavigable extends JavaSequenceNavigable {
    public KotlinSequenceNavigable(Project project) { super(project); }
}
