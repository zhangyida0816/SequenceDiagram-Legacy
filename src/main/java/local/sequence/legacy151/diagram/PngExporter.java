package local.sequence.legacy151.diagram;

import com.intellij.openapi.progress.ProgressManager;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;
import javax.imageio.ImageIO;

public final class PngExporter {
    public enum Mode { ORIGINAL, FIT, TILES }
    private static final int TILE = 2048;
    private final Display.Prepared prepared;
    private final Color background;
    private final Dimension size;

    public PngExporter(Display.Prepared prepared, Color background) {
        this.prepared = prepared;
        this.background = background;
        size = prepared.fullSize();
    }

    public long bytes() {
        return Math.multiplyExact(4L * size.width, size.height);
    }

    private static long budget() {
        Runtime vm = Runtime.getRuntime();
        long headroom = vm.maxMemory() - (vm.totalMemory() - vm.freeMemory());
        return Math.min(96L << 20, Math.min(vm.maxMemory() / 8, headroom / 4));
    }

    public boolean fits() { return bytes() <= budget(); }

    public void save(Path file, Mode mode) throws IOException {
        if (prepared.diagram().isEmpty()) throw new IOException("Empty diagram.");
        SafeFiles.replace(file, tmp -> {
            try (var out = new BufferedOutputStream(Files.newOutputStream(tmp))) {
                if (mode == Mode.TILES) {
                    tiles(out);
                } else {
                    double scale = mode == Mode.ORIGINAL ? 1.0 : Math.min(1.0, Math.sqrt((double)budget() / bytes()) * 0.98);
                    render(out, 0, 0, (int)Math.ceil(size.width * scale), (int)Math.ceil(size.height * scale), scale);
                }
            }
        });
    }

    private void tiles(OutputStream out) throws IOException {
        try (var zip = new ZipOutputStream(out)) {
            zip.setLevel(Deflater.NO_COMPRESSION);
            int rows = Math.ceilDiv(size.height, TILE), cols = Math.ceilDiv(size.width, TILE);
            var indicator = ProgressManager.getInstance().getProgressIndicator();
            for (int row = 0; row < rows; row++) {
                for (int col = 0; col < cols; col++) {
                    if (indicator != null) indicator.setText2("PNG row " + (row+1) + "/" + rows + ", column " + (col+1) + "/" + cols);
                    int x = col*TILE, y = row*TILE;
                    zip.putNextEntry(new ZipEntry("row-" + (row+1) + "-col-" + (col+1) + ".png"));
                    render(zip, x, y, Math.min(TILE, size.width-x), Math.min(TILE, size.height-y), 1.0);
                    zip.closeEntry();
                }
            }
        }
    }

    private void render(OutputStream out, int x, int y, int width, int height, double scale) throws IOException {
        ProgressManager.checkCanceled();
        if (width < 1 || height < 1 || (long)width * height > budget()/4)
            throw new IOException("Not enough free heap for this image. Use tiled PNG or PlantUML.");
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setColor(background);
            g.fillRect(0,0,width,height);
            g.translate(-x,-y);
            g.scale(scale,scale);
            Display.setupGraphics(g);
            prepared.diagram().paintHeader(g);
            g.translate(0,prepared.diagram().getPreferredHeaderSize().height);
            prepared.diagram().paint(g);
        } finally { g.dispose(); }
        ProgressManager.checkCanceled();
        if (!ImageIO.write(image, "png", out)) throw new IOException("PNG encoder unavailable.");
        image.flush();
    }
}
