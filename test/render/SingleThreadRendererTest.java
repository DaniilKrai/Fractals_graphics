package render;

import config.AffineParams;
import config.FlameConfig;
import config.FunctionConfig;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

final class SingleThreadRendererTest {
    @Test
    void smallRenderCreatesNonBlackImageWithExpectedSize() {
        FlameConfig config = testConfig(123.5);

        BufferedImage image = new SingleThreadRenderer().render(config);

        assertEquals(80, image.getWidth());
        assertEquals(60, image.getHeight());
        assertFalse(isFullyBlack(image));
    }

    @Test
    void renderIsDeterministicForSameSeed() {
        FlameConfig config = testConfig(77.25);

        BufferedImage first = new SingleThreadRenderer().render(config);
        BufferedImage second = new SingleThreadRenderer().render(config);

        assertEquals(fingerprint(first), fingerprint(second));
    }

    @Test
    void renderWithSymmetryCreatesNonBlackImage() {
        FlameConfig config = new FlameConfig(
            80,
            60,
            12.0,
            2_000,
            "ignored.png",
            1,
            4,
            List.of(
                new AffineParams(0.55, 0.0, -0.45, 0.0, 0.55, 0.0),
                new AffineParams(0.55, 0.0, 0.45, 0.0, 0.55, 0.0)
            ),
            List.of(
                new FunctionConfig("polar", 1.0),
                new FunctionConfig("swirl", 0.8)
            )
        );

        BufferedImage image = new SingleThreadRenderer().render(config);

        assertEquals(80, image.getWidth());
        assertEquals(60, image.getHeight());
        assertFalse(isFullyBlack(image));
    }

    private static FlameConfig testConfig(double seed) {
        return new FlameConfig(
            80,
            60,
            seed,
            2_000,
            "ignored.png",
            1,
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
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) & 0x00FFFFFF) != 0) {
                    return false;
                }
            }
        }
        return true;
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
