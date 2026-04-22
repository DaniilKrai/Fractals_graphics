package config;

import java.util.List;

public record FlameConfig(
    int width,
    int height,
    double seed,
    int iterationCount,
    String outputPath,
    int threads,
    int symmetryLevel,
    List<AffineParams> affineParams,
    List<FunctionConfig> functions
) {
}
