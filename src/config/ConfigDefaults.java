package config;

import java.util.List;

final class ConfigDefaults {
    private ConfigDefaults() {
    }

    static FlameConfig flameConfig() {
        return new FlameConfig(
            1920,
            1080,
            5.0,
            2500,
            "result.png",
            1,
            1,
            List.of(
                new AffineParams(0.5, 0.0, -0.5, 0.0, 0.5, 0.0),
                new AffineParams(0.5, 0.0, 0.5, 0.0, 0.5, 0.0)
            ),
            List.of(
                new FunctionConfig("swirl", 1.0),
                new FunctionConfig("horseshoe", 0.8)
            )
        );
    }
}
