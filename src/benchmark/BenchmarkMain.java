package benchmark;

import config.AffineParams;
import config.FlameConfig;
import config.FunctionConfig;
import render.ImageWriter;
import render.Renderer;
import render.RendererSelector;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class BenchmarkMain {
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private static final int ITERATION_COUNT = 2_000_000;
    private static final double SEED = 32.123531;
    private static final int[] THREAD_COUNTS = {1, 2, 4, 8};
    private static final int MEASURED_RUNS = 3;
    private static final Path OUTPUT_DIR = Path.of("build", "benchmark");
    private static final Path REPORT_PATH = Path.of("BENCHMARK.md");

    private BenchmarkMain() {
    }

    public static void main(String[] args) {
        try {
            Files.createDirectories(OUTPUT_DIR);
            List<BenchmarkResult> results = new ArrayList<>();
            for (int threads : THREAD_COUNTS) {
                runWarmUp(threads);
                long[] runTimes = new long[MEASURED_RUNS];
                for (int runIndex = 0; runIndex < MEASURED_RUNS; runIndex++) {
                    runTimes[runIndex] = runMeasured(threads, runIndex + 1);
                }
                results.add(new BenchmarkResult(threads, runTimes, median(runTimes)));
            }
            writeReport(results);
            System.out.println("Benchmark report written to " + REPORT_PATH.toAbsolutePath());
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to write benchmark output", exception);
        }
    }

    private static void runWarmUp(int threads) {
        System.out.println("Warm-up: threads=" + threads);
        renderAndWrite(threads, OUTPUT_DIR.resolve("warmup-" + threads + "threads.png"));
    }

    private static long runMeasured(int threads, int runNumber) {
        System.out.println("Measured run " + runNumber + ": threads=" + threads);
        Path outputPath = OUTPUT_DIR.resolve("threads-" + threads + "-run-" + runNumber + ".png");
        long startedAt = System.nanoTime();
        renderAndWrite(threads, outputPath);
        long elapsedNanos = System.nanoTime() - startedAt;
        long elapsedMillis = elapsedNanos / 1_000_000L;
        System.out.println("Measured run " + runNumber + " finished: " + elapsedMillis + " ms");
        return elapsedMillis;
    }

    private static void renderAndWrite(int threads, Path outputPath) {
        FlameConfig config = benchmarkConfig(threads, outputPath.toString());
        Renderer renderer = new RendererSelector().select(config);
        BufferedImage image = renderer.render(config);
        new ImageWriter().writePng(image, outputPath);
    }

    private static FlameConfig benchmarkConfig(int threads, String outputPath) {
        return new FlameConfig(
            WIDTH,
            HEIGHT,
            SEED,
            ITERATION_COUNT,
            outputPath,
            threads,
            1,
            List.of(
                new AffineParams(0.55, 0.0, -0.45, 0.0, 0.55, 0.0),
                new AffineParams(0.55, 0.0, 0.45, 0.0, 0.55, 0.0),
                new AffineParams(0.45, -0.2, 0.0, 0.2, 0.45, 0.35)
            ),
            List.of(
                new FunctionConfig("swirl", 1.0),
                new FunctionConfig("horseshoe", 0.8),
                new FunctionConfig("spherical", 0.7),
                new FunctionConfig("sinusoidal", 0.5),
                new FunctionConfig("polar", 0.4)
            )
        );
    }

    private static long median(long[] values) {
        long[] copy = Arrays.copyOf(values, values.length);
        Arrays.sort(copy);
        return copy[copy.length / 2];
    }

    private static void writeReport(List<BenchmarkResult> results) throws IOException {
        long singleThreadMedian = results.stream()
            .filter(result -> result.threads() == 1)
            .findFirst()
            .orElseThrow()
            .medianMillis();

        StringBuilder report = new StringBuilder();
        report.append("# Benchmark Results\n\n");
        report.append("Generated at: ")
            .append(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
            .append("\n\n");
        report.append("## Configuration\n\n");
        report.append("- Width: ").append(WIDTH).append("\n");
        report.append("- Height: ").append(HEIGHT).append("\n");
        report.append("- Iteration count: ").append(ITERATION_COUNT).append("\n");
        report.append("- Seed: ").append(SEED).append("\n");
        report.append("- Measured runs per thread count: ").append(MEASURED_RUNS).append("\n");
        report.append("- Warm-up runs per thread count: 1\n");
        report.append("- Output directory: `").append(OUTPUT_DIR).append("`\n");
        report.append("- Functions: `swirl:1.0,horseshoe:0.8,spherical:0.7,sinusoidal:0.5,polar:0.4`\n");
        report.append("- Affine transforms: 3 fixed transforms\n");
        report.append("- Time includes render and PNG writing.\n\n");
        report.append("## Results\n\n");
        report.append("| Threads | Run 1 (ms) | Run 2 (ms) | Run 3 (ms) | Median (ms) | Speedup vs 1 thread |\n");
        report.append("|---------|------------|------------|------------|-------------|---------------------|\n");
        for (BenchmarkResult result : results) {
            double speedup = (double) singleThreadMedian / result.medianMillis();
            report.append("| ")
                .append(result.threads()).append(" | ")
                .append(result.runTimesMillis()[0]).append(" | ")
                .append(result.runTimesMillis()[1]).append(" | ")
                .append(result.runTimesMillis()[2]).append(" | ")
                .append(result.medianMillis()).append(" | ")
                .append(String.format(Locale.US, "%.2fx", speedup)).append(" |\n");
        }
        report.append("\n## Summary\n\n");
        report.append(summary(results, singleThreadMedian));

        Files.writeString(REPORT_PATH, report.toString());
    }

    private static String summary(List<BenchmarkResult> results, long singleThreadMedian) {
        BenchmarkResult best = results.stream()
            .min((left, right) -> Long.compare(left.medianMillis(), right.medianMillis()))
            .orElseThrow();
        if (best.threads() == 1) {
            return "На этом запуске многопоточный режим не ускорил рендер. Возможные причины: overhead создания задач, merge локальных буферов, PNG writing и bounds pass остаются однопоточными\n";
        }
        double speedup = (double) singleThreadMedian / best.medianMillis();
        return "Многопоточный режим ускорил рендер. Лучший median показал режим `"
            + best.threads() + "` потоков: `" + String.format(Locale.US, "%.2fx", speedup)
            + "` относительно 1 потока. Ускорение может быть неидеальным из-за overhead worker-задач, merge локальных буферов, PNG writing и однопоточного bounds pass\n";
    }

    private record BenchmarkResult(int threads, long[] runTimesMillis, long medianMillis) {
    }
}
