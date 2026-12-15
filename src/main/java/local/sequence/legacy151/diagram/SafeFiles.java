package local.sequence.legacy151.diagram;

import com.intellij.openapi.progress.ProgressManager;
import java.nio.file.*;
import java.io.*;

public final class SafeFiles {
    private SafeFiles() {}

    @FunctionalInterface public interface Writer {
        void write(Path temporary) throws IOException;
    }

    public static void writeText(Path target, String text) throws IOException {
        if (text == null || text.isBlank()) throw new IOException("Nothing to export.");
        replace(target, tmp -> Files.writeString(tmp, text));
    }

    public static void replace(Path target, Writer writer) throws IOException {
        Path tmp = Files.createTempFile(target.toAbsolutePath().getParent(), ".sequence-", ".tmp");
        try {
            writer.write(tmp);
            if (Files.size(tmp) == 0) throw new IOException("Empty export.");
            ProgressManager.checkCanceled();
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
