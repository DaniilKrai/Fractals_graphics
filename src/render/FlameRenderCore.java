package render;

import config.AffineParams;
import config.FlameConfig;
import config.FunctionConfig;
import org.slf4j.Logger;
import transform.Point;
import transform.Variation;

import java.util.List;
import java.util.Random;

final class FlameRenderCore {
    static final int WARM_UP_ITERATIONS = 20;
    private static final int MIN_BOUNDS_ITERATIONS = 1_000;
    private static final double EPSILON = 1e-12;

    private FlameRenderCore() {
    }

    static RenderFunction[] prepareFunctions(List<FunctionConfig> configs) {
        RenderFunction[] functions = new RenderFunction[configs.size()];
        double totalWeight = 0.0;
        for (int index = 0; index < configs.size(); index++) {
            FunctionConfig config = configs.get(index);
            totalWeight += config.weight();
            functions[index] = new RenderFunction(Variation.fromName(config.name()), totalWeight);
        }
        return functions;
    }

    static RgbColor[][] createBaseColors(int affineCount, int functionCount) {
        RgbColor[][] colors = new RgbColor[affineCount][functionCount];
        for (int affineIndex = 0; affineIndex < affineCount; affineIndex++) {
            for (int functionIndex = 0; functionIndex < functionCount; functionIndex++) {
                colors[affineIndex][functionIndex] = colorFor(affineIndex, functionIndex);
            }
        }
        return colors;
    }

    static Bounds estimateBounds(FlameConfig config, RenderFunction[] functions, Logger logger) {
        logger.info("Starting bounds pass");
        int iterations = Math.max(MIN_BOUNDS_ITERATIONS, Math.min(50_000, config.iterationCount()));
        Random random = new Random(Double.doubleToLongBits(config.seed()) ^ 0x6A09E667F3BCC909L);
        Point2D point = randomStart(random);

        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        int validPoints = 0;

        for (int iteration = 0; iteration < WARM_UP_ITERATIONS + iterations; iteration++) {
            StepResult step = nextPoint(point, config.affineParams(), functions, random);
            point = step.point();
            if (!point.isFinite()) {
                point = randomStart(random);
                continue;
            }
            if (iteration < WARM_UP_ITERATIONS) {
                continue;
            }
            for (int symmetryIndex = 0; symmetryIndex < config.symmetryLevel(); symmetryIndex++) {
                Point2D rotated = rotate(point, symmetryIndex, config.symmetryLevel());
                minX = Math.min(minX, rotated.x());
                maxX = Math.max(maxX, rotated.x());
                minY = Math.min(minY, rotated.y());
                maxY = Math.max(maxY, rotated.y());
                validPoints++;
            }
        }

        if (validPoints == 0 || !Double.isFinite(minX) || !Double.isFinite(maxX)
            || !Double.isFinite(minY) || !Double.isFinite(maxY)
            || maxX - minX <= EPSILON || maxY - minY <= EPSILON) {
            throw new RenderException("Bounds pass produced degenerate attractor bounds");
        }
        return addPadding(new Bounds(minX, maxX, minY, maxY));
    }

    static StepResult nextPoint(
        Point2D current,
        List<AffineParams> affineParams,
        RenderFunction[] functions,
        Random random
    ) {
        int affineIndex = random.nextInt(affineParams.size());
        int functionIndex = chooseFunction(functions, random.nextDouble());
        Point2D affinePoint = applyAffine(current, affineParams.get(affineIndex));
        Point variationPoint = functions[functionIndex].variation().apply(new Point(affinePoint.x(), affinePoint.y()));
        return new StepResult(new Point2D(variationPoint.x(), variationPoint.y()), affineIndex, functionIndex);
    }

    static void addPointToHistogram(
        Point2D point,
        RgbColor color,
        Bounds bounds,
        HistogramBuffer histogram,
        int width,
        int height,
        int symmetryLevel
    ) {
        for (int index = 0; index < symmetryLevel; index++) {
            Point2D rotated = rotate(point, index, symmetryLevel);
            addSinglePointToHistogram(rotated, color, bounds, histogram, width, height);
        }
    }

    private static Point2D rotate(Point2D point, int index, int symmetryLevel) {
        double angle = 2.0 * Math.PI * index / symmetryLevel;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Point2D(
            point.x() * cos - point.y() * sin,
            point.x() * sin + point.y() * cos
        );
    }

    private static void addSinglePointToHistogram(
        Point2D point,
        RgbColor color,
        Bounds bounds,
        HistogramBuffer histogram,
        int width,
        int height
    ) {
        if (point.x() < bounds.minX() || point.x() > bounds.maxX()
            || point.y() < bounds.minY() || point.y() > bounds.maxY()) {
            return;
        }
        int pixelX = (int) ((point.x() - bounds.minX()) / bounds.width() * (width - 1));
        int pixelY = (int) ((bounds.maxY() - point.y()) / bounds.height() * (height - 1));
        histogram.addHit(pixelX, pixelY, color);
    }

    static Point2D randomStart(Random random) {
        return new Point2D(random.nextDouble(-1.0, 1.0), random.nextDouble(-1.0, 1.0));
    }

    static long workerSeed(long baseSeed, int workerIndex) {
        return mix(baseSeed ^ ((long) workerIndex + 1) * 0x9E3779B97F4A7C15L);
    }

    private static int chooseFunction(RenderFunction[] functions, double randomValue) {
        double scaled = randomValue * functions[functions.length - 1].cumulativeWeight();
        for (int index = 0; index < functions.length; index++) {
            if (scaled < functions[index].cumulativeWeight()) {
                return index;
            }
        }
        return functions.length - 1;
    }

    private static Point2D applyAffine(Point2D point, AffineParams params) {
        return new Point2D(
            params.a() * point.x() + params.b() * point.y() + params.c(),
            params.d() * point.x() + params.e() * point.y() + params.f()
        );
    }

    private static RgbColor colorFor(int affineIndex, int functionIndex) {
        long value = 0x9E3779B97F4A7C15L;
        value ^= (long) (affineIndex + 1) * 0xBF58476D1CE4E5B9L;
        value ^= (long) (functionIndex + 1) * 0x94D049BB133111EBL;
        value = mix(value);
        double red = ((value >>> 40) & 0xFF) / 255.0;
        double green = ((value >>> 24) & 0xFF) / 255.0;
        double blue = ((value >>> 8) & 0xFF) / 255.0;
        return new RgbColor(red, green, blue);
    }

    private static long mix(long value) {
        value ^= value >>> 30;
        value *= 0xBF58476D1CE4E5B9L;
        value ^= value >>> 27;
        value *= 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return value;
    }

    private static Bounds addPadding(Bounds bounds) {
        double paddingX = bounds.width() * 0.05;
        double paddingY = bounds.height() * 0.05;
        return new Bounds(
            bounds.minX() - paddingX,
            bounds.maxX() + paddingX,
            bounds.minY() - paddingY,
            bounds.maxY() + paddingY
        );
    }
}
