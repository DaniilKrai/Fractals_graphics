package render;

import config.AffineParams;
import config.FlameConfig;
import config.FunctionConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

final class RendererSelectorTest {
    @Test
    void selectsSingleThreadRendererForOneThread() {
        Renderer renderer = new RendererSelector().select(configWithThreads(1));

        assertInstanceOf(SingleThreadRenderer.class, renderer);
    }

    @Test
    void selectsMultiThreadRendererForMoreThanOneThread() {
        Renderer renderer = new RendererSelector().select(configWithThreads(4));

        assertInstanceOf(MultiThreadRenderer.class, renderer);
    }

    private static FlameConfig configWithThreads(int threads) {
        return new FlameConfig(
            20,
            20,
            1.0,
            100,
            "ignored.png",
            threads,
            1,
            List.of(new AffineParams(0.5, 0.0, 0.0, 0.0, 0.5, 0.0)),
            List.of(new FunctionConfig("sinusoidal", 1.0))
        );
    }
}
