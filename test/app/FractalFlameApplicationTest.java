package app;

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

final class FractalFlameApplicationTest {
    @TempDir
    Path tempDir;

    @Test
    void fullRunWithSmallJsonConfigCreatesPng() throws IOException {
        Path output = tempDir.resolve("result.png");
        Path config = tempDir.resolve("config.json");
        Files.writeString(config, """
            {
              "size": {"width": 64, "height": 48},
              "iteration_count": 1500,
              "output_path": "%s",
              "threads": 1,
              "seed": 4.25,
              "functions": [
                {"name": "sinusoidal", "weight": 1.0},
                {"name": "swirl", "weight": 0.7}
              ],
              "affine_params": [
                {"a": 0.55, "b": 0.0, "c": -0.45, "d": 0.0, "e": 0.55, "f": 0.0},
                {"a": 0.55, "b": 0.0, "c": 0.45, "d": 0.0, "e": 0.55, "f": 0.0}
              ]
            }
            """.formatted(output.toString().replace("\\", "\\\\")));

        int exitCode = new FractalFlameApplication().run(new String[]{"--config", config.toString()});

        assertEquals(0, exitCode);
        assertTrue(Files.exists(output));
        BufferedImage image = ImageIO.read(output.toFile());
        assertNotNull(image);
        assertEquals(64, image.getWidth());
        assertEquals(48, image.getHeight());
    }

    @Test
    void fullRunWithFourThreadsCreatesPng() throws IOException {
        Path output = tempDir.resolve("multi-result.png");
        Path config = tempDir.resolve("multi-config.json");
        Files.writeString(config, """
            {
              "size": {"width": 64, "height": 48},
              "iteration_count": 1500,
              "output_path": "%s",
              "threads": 4,
              "seed": 8.5,
              "functions": [
                {"name": "sinusoidal", "weight": 1.0},
                {"name": "swirl", "weight": 0.7}
              ],
              "affine_params": [
                {"a": 0.55, "b": 0.0, "c": -0.45, "d": 0.0, "e": 0.55, "f": 0.0},
                {"a": 0.55, "b": 0.0, "c": 0.45, "d": 0.0, "e": 0.55, "f": 0.0}
              ]
            }
            """.formatted(output.toString().replace("\\", "\\\\")));

        int exitCode = new FractalFlameApplication().run(new String[]{"--config", config.toString()});

        assertEquals(0, exitCode);
        assertTrue(Files.exists(output));
        BufferedImage image = ImageIO.read(output.toFile());
        assertNotNull(image);
        assertEquals(64, image.getWidth());
        assertEquals(48, image.getHeight());
    }
}
