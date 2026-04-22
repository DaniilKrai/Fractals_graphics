package render;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ImageWriterTest {
    @TempDir
    Path tempDir;

    @Test
    void writesPngFile() throws IOException {
        BufferedImage image = new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB);
        image.setRGB(1, 1, 0x12_34_56);
        Path output = tempDir.resolve("image.png");

        new ImageWriter().writePng(image, output);

        assertTrue(Files.exists(output));
        BufferedImage read = ImageIO.read(output.toFile());
        assertNotNull(read);
        assertEquals(3, read.getWidth());
        assertEquals(2, read.getHeight());
        assertEquals(0x12_34_56, read.getRGB(1, 1) & 0x00FFFFFF);
    }
}
