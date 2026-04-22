package render;

import config.FlameConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public final class MultiThreadRenderer implements Renderer {
    private static final Logger LOGGER = LoggerFactory.getLogger(MultiThreadRenderer.class);

    @Override
    public BufferedImage render(FlameConfig config) {
        LOGGER.info("Starting multi-thread render");
        LOGGER.info("Render parameters: {}x{}, iterations={}, seed={}, threads={}, functions={}, affineTransforms={}",
            config.width(), config.height(), config.iterationCount(), config.seed(), config.threads(),
            config.functions().size(), config.affineParams().size());

        RenderFunction[] functions = FlameRenderCore.prepareFunctions(config.functions());
        RgbColor[][] baseColors = FlameRenderCore.createBaseColors(config.affineParams().size(), functions.length);

        Bounds bounds = FlameRenderCore.estimateBounds(config, functions, LOGGER);
        LOGGER.info("Estimated bounds: x=[{}, {}], y=[{}, {}]", bounds.minX(), bounds.maxX(), bounds.minY(), bounds.maxY());

        HistogramBuffer histogram = renderInParallel(config, functions, baseColors, bounds);
        if (histogram.totalHits() == 0) {
            throw new RenderException("Multi-thread render produced no visible points inside estimated bounds");
        }
        return histogram.toImage();
    }

    private HistogramBuffer renderInParallel(
        FlameConfig config,
        RenderFunction[] functions,
        RgbColor[][] baseColors,
        Bounds bounds
    ) {
        LOGGER.info("Starting parallel render pass with {} threads", config.threads());
        ExecutorService executorService = Executors.newFixedThreadPool(config.threads());
        AtomicLong completedIterations = new AtomicLong();
        MultiThreadProgressLogger progressLogger = new MultiThreadProgressLogger(config.iterationCount(), completedIterations);
        List<Future<HistogramBuffer>> futures = new ArrayList<>();
        long baseSeed = Double.doubleToLongBits(config.seed());

        try {
            int baseIterations = config.iterationCount() / config.threads();
            int remainder = config.iterationCount() % config.threads();
            for (int workerIndex = 0; workerIndex < config.threads(); workerIndex++) {
                int iterations = baseIterations + (workerIndex < remainder ? 1 : 0);
                long workerSeed = FlameRenderCore.workerSeed(baseSeed, workerIndex);
                RenderTask task = new RenderTask(workerIndex, iterations, workerSeed, config, functions, baseColors,
                    bounds, completedIterations, progressLogger);
                futures.add(executorService.submit(task::run));
            }

            HistogramBuffer merged = new HistogramBuffer(config.width(), config.height());
            for (int index = 0; index < futures.size(); index++) {
                try {
                    merged.mergeFrom(futures.get(index).get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new RenderException("Multi-thread render was interrupted", exception);
                } catch (ExecutionException exception) {
                    LOGGER.error("Worker {} failed in multi-thread renderer", index, exception.getCause());
                    throw new RenderException("Worker " + index + " failed in multi-thread renderer", exception.getCause());
                }
            }
            return merged;
        } finally {
            shutdown(executorService);
        }
    }

    private static void shutdown(ExecutorService executorService) {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                List<Runnable> unfinishedTasks = executorService.shutdownNow();
                throw new RenderException("ExecutorService did not terminate; unfinished tasks: " + unfinishedTasks.size());
            }
        } catch (InterruptedException exception) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
            throw new RenderException("Interrupted while shutting down render thread pool", exception);
        }
    }

    private static final class RenderTask {
        private final int workerIndex;
        private final int iterations;
        private final long seed;
        private final FlameConfig config;
        private final RenderFunction[] functions;
        private final RgbColor[][] baseColors;
        private final Bounds bounds;
        private final AtomicLong completedIterations;
        private final MultiThreadProgressLogger progressLogger;

        private RenderTask(
            int workerIndex,
            int iterations,
            long seed,
            FlameConfig config,
            RenderFunction[] functions,
            RgbColor[][] baseColors,
            Bounds bounds,
            AtomicLong completedIterations,
            MultiThreadProgressLogger progressLogger
        ) {
            this.workerIndex = workerIndex;
            this.iterations = iterations;
            this.seed = seed;
            this.config = config;
            this.functions = functions;
            this.baseColors = baseColors;
            this.bounds = bounds;
            this.completedIterations = completedIterations;
            this.progressLogger = progressLogger;
        }

        private HistogramBuffer run() {
            try {
                HistogramBuffer histogram = new HistogramBuffer(config.width(), config.height());
                Random random = new Random(seed);
                Point2D point = FlameRenderCore.randomStart(random);
                RgbColor colorState = new RgbColor(0.0, 0.0, 0.0);

                for (int iteration = 0; iteration < FlameRenderCore.WARM_UP_ITERATIONS + iterations; iteration++) {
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
                        long completed = completedIterations.incrementAndGet();
                        progressLogger.log(completed);
                    }
                }
                return histogram;
            } catch (RuntimeException exception) {
                LOGGER.error("Worker {} failed", workerIndex, exception);
                throw exception;
            }
        }
    }

    private static final class MultiThreadProgressLogger {
        private final int total;
        private final AtomicLong completedIterations;
        private final AtomicInteger nextPercent = new AtomicInteger(5);

        private MultiThreadProgressLogger(int total, AtomicLong completedIterations) {
            this.total = total;
            this.completedIterations = completedIterations;
        }

        private void log(long completed) {
            int percent = (int) (completed * 100 / total);
            int expected = nextPercent.get();
            while (percent >= expected) {
                if (nextPercent.compareAndSet(expected, expected + 5)) {
                    LOGGER.info("Render progress: {}% ({}/{})", expected, completedIterations.get(), total);
                }
                expected = nextPercent.get();
            }
        }
    }
}
