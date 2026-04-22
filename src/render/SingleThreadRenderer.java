package render;

import config.FlameConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.util.Random;

public final class SingleThreadRenderer implements Renderer {
    private static final Logger LOGGER = LoggerFactory.getLogger(SingleThreadRenderer.class);

    @Override
    public BufferedImage render(FlameConfig config) {
        LOGGER.info("Starting single-thread render");
        LOGGER.info("Render parameters: {}x{}, iterations={}, seed={}, functions={}, affineTransforms={}",
            config.width(), config.height(), config.iterationCount(), config.seed(),
            config.functions().size(), config.affineParams().size());

        RenderFunction[] functions = FlameRenderCore.prepareFunctions(config.functions());
        RgbColor[][] baseColors = FlameRenderCore.createBaseColors(config.affineParams().size(), functions.length);

        Bounds bounds = FlameRenderCore.estimateBounds(config, functions, LOGGER);
        LOGGER.info("Estimated bounds: x=[{}, {}], y=[{}, {}]", bounds.minX(), bounds.maxX(), bounds.minY(), bounds.maxY());

        HistogramBuffer histogram = new HistogramBuffer(config.width(), config.height());
        renderToHistogram(config, functions, baseColors, bounds, histogram);
        if (histogram.totalHits() == 0) {
            throw new RenderException("Render produced no visible points inside estimatedd bounds");
        }
        return histogram.toImage();
    }

    private void renderToHistogram(
        FlameConfig config,
        RenderFunction[] functions,
        RgbColor[][] baseColors,
        Bounds bounds,
        HistogramBuffer histogram
    ) {
        LOGGER.info("Starting render pass");
        Random random = new Random(Double.doubleToLongBits(config.seed()));
        Point2D point = FlameRenderCore.randomStart(random);
        RgbColor colorState = new RgbColor(0.0, 0.0, 0.0);
        ProgressLogger progressLogger = new ProgressLogger(config.iterationCount());

        for (int iteration = 0; iteration < FlameRenderCore.WARM_UP_ITERATIONS + config.iterationCount(); iteration++) {
            StepResult step = FlameRenderCore.nextPoint(point, config.affineParams(), functions, random);
            point = step.point();
            if (!point.isFinite()) {
                point = FlameRenderCore.randomStart(random);
                continue;
            }

            RgbColor baseColor = baseColors[step.affineIndex()][step.functionIndex()];
            colorState = colorState.averageWith(baseColor);

            if (iteration >= FlameRenderCore.WARM_UP_ITERATIONS) {
                FlameRenderCore.addPointToHistogram(
                    point, colorState, bounds, histogram, config.width(), config.height(), config.symmetryLevel());
                progressLogger.log(iteration - FlameRenderCore.WARM_UP_ITERATIONS + 1);
            }
        }
    }

    private static final class ProgressLogger {
        private final int total;
        private int nextPercent = 5;

        private ProgressLogger(int total) {
            this.total = total;
        }

        private void log(int completed) {
            int percent = completed * 100 / total;
            if (percent >= nextPercent) {
                LOGGER.info("Render progress: {}% ({}/{})", percent, completed, total);
                nextPercent += 5;
            }
        }
    }
}
