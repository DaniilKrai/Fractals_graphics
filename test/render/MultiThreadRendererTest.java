package render;

import config.AffineParams;
import config.FlameConfig;
import config.FunctionConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MultiThreadRendererTest {
    @TempDir
    Path tempDir;

    @Test
    void smallMultiThreadRenderCreatesPngWithExpectedSize() {
        FlameConfig config = testConfig(4, 19.5);
        BufferedImage image = new MultiThreadRenderer().render(config);
        Path output = tempDir.resolve("multi.png");

        new ImageWriter().writePng(image, output);

        assertTrue(Files.exists(output));
        assertEquals(90, image.getWidth());
        assertEquals(70, image.getHeight());
        assertFalse(isFullyBlack(image));
    }

    @Test
    void multiThreadRenderIsDeterministicForSameSeedAndThreadCount() {
        FlameConfig config = testConfig(4, 42.125);

        BufferedImage first = new MultiThreadRenderer().render(config);
        BufferedImage second = new MultiThreadRenderer().render(config);

        assertEquals(fingerprint(first), fingerprint(second));
    }

    @Test
    void singleAndMultiThreadRenderProduceValidImagesWithCloseNonBlackPixelCount() {
        FlameConfig singleConfig = testConfig(1, 7.75);
        FlameConfig multiConfig = testConfig(4, 7.75);

        BufferedImage singleImage = new SingleThreadRenderer().render(singleConfig);
        BufferedImage multiImage = new MultiThreadRenderer().render(multiConfig);

        assertEquals(singleImage.getWidth(), multiImage.getWidth());
        assertEquals(singleImage.getHeight(), multiImage.getHeight());
        assertFalse(isFullyBlack(singleImage));
        assertFalse(isFullyBlack(multiImage));

        int singlePixels = nonBlackPixelCount(singleImage);
        int multiPixels = nonBlackPixelCount(multiImage);
        double ratio = (double) Math.min(singlePixels, multiPixels) / Math.max(singlePixels, multiPixels);
        assertTrue(ratio > 0.25, "non-black pixel counts should be reasonably close");
    }

    private static FlameConfig testConfig(int threads, double seed) {
        return new FlameConfig(
            90,
            70,
            seed,
            3_000,
            "ignored.png",
            threads,
            1,
            List.of(
                new AffineParams(0.55, 0.0, -0.45, 0.0, 0.55, 0.0),
                new AffineParams(0.55, 0.0, 0.45, 0.0, 0.55, 0.0),
                new AffineParams(0.45, -0.2, 0.0, 0.2, 0.45, 0.35)
            ),
            List.of(
                new FunctionConfig("sinusoidal", 1.0),
                new FunctionConfig("swirl", 0.8),
                new FunctionConfig("horseshoe", 0.6)
            )
        );
    }

    private static boolean isFullyBlack(BufferedImage image) {
        return nonBlackPixelCount(image) == 0;
    }

    private static int nonBlackPixelCount(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) & 0x00FFFFFF) != 0) {
                    count++;
                }
            }
        }
        return count;
    }

    private static long fingerprint(BufferedImage image) {
        long hash = 1125899906842597L;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                hash = 31 * hash + image.getRGB(x, y);
            }
        }
        return hash;
    }
}
