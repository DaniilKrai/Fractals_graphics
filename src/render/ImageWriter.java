package render;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ImageWriter {
    public void writePng(BufferedImage image, Path outputPath) {
        try {
            Path parent = outputPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            boolean written = ImageIO.write(image, "png", outputPath.toFile());
            if (!written) {
                throw new RenderException("PNG writer is not available");
            }
        } catch (IOException exception) {
            throw new RenderException("Failed to save PNG to " + outputPath, exception);
        }
    }
}
