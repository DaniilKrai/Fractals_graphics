package config;

import java.util.List;

final class ConfigOverride {
    Integer width;
    Integer height;
    Double seed;
    Integer iterationCount;
    String outputPath;
    Integer threads;
    Integer symmetryLevel;
    List<AffineParams> affineParams;
    List<FunctionConfig> functions;

    static FlameConfig merge(FlameConfig defaults, ConfigOverride json, ConfigOverride cli) {
        ConfigOverride emptyJson = json == null ? new ConfigOverride() : json;
        ConfigOverride emptyCli = cli == null ? new ConfigOverride() : cli;

        return new FlameConfig(
            choose(defaults.width(), emptyJson.width, emptyCli.width),
            choose(defaults.height(), emptyJson.height, emptyCli.height),
            choose(defaults.seed(), emptyJson.seed, emptyCli.seed),
            choose(defaults.iterationCount(), emptyJson.iterationCount, emptyCli.iterationCount),
            choose(defaults.outputPath(), emptyJson.outputPath, emptyCli.outputPath),
            choose(defaults.threads(), emptyJson.threads, emptyCli.threads),
            choose(defaults.symmetryLevel(), emptyJson.symmetryLevel, emptyCli.symmetryLevel),
            choose(defaults.affineParams(), emptyJson.affineParams, emptyCli.affineParams),
            choose(defaults.functions(), emptyJson.functions, emptyCli.functions)
        );
    }

    private static <T> T choose(T defaults, T json, T cli) {
        if (cli != null) {
            return cli;
        }
        if (json != null) {
            return json;
        }
        return defaults;
    }
}
