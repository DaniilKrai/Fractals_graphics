
package config;

import transform.Variation;

final class ConfigValidator {
    void validate(FlameConfig config) {
        positive(config.width(), "width");
        positive(config.height(), "height");
        positive(config.iterationCount(), "iteration_count");
        positive(config.threads(), "threads");
        positive(config.symmetryLevel(), "symmetry_level");
        finite(config.seed(), "seed");

        if (config.outputPath() == null || config.outputPath().isBlank()) {
            throw new ValidationException("output_path", "must not be blank");
        }
        if (!config.outputPath().toLowerCase().endsWith(".png")) {
            throw new ValidationException("output_path", "must point to a .png file");
        }
        if (config.affineParams() == null || config.affineParams().isEmpty()) {
            throw new ValidationException("affine_params", "must contain at least one affine transform");
        }
        for (AffineParams affineParams : config.affineParams()) {
            validateAffineParams(affineParams);
        }
        if (config.functions() == null || config.functions().isEmpty()) {
            throw new ValidationException("functions", "must contain at least one function");
        }
        for (FunctionConfig function : config.functions()) {
            validateFunction(function);
        }
    }

    private static void positive(int value, String location) {
        if (value <= 0) {
            throw new ValidationException(location, "must be positive");
        }
    }

    private static void finite(double value, String location) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new ValidationException(location, "must be finite double");
        }
    }

    private static void validateAffineParams(AffineParams affineParams) {
        finite(affineParams.a(), "affine_params.a");
        finite(affineParams.b(), "affine_params.b");
        finite(affineParams.c(), "affine_params.c");
        finite(affineParams.d(), "affine_params.d");
        finite(affineParams.e(), "affine_params.e");
        finite(affineParams.f(), "affine_params.f");
    }

    private static void validateFunction(FunctionConfig function) {
        if (function.name() == null || function.name().isBlank()) {
            throw new ValidationException("functions", "function name must not be blank");
        }
        if (function.weight() <= 0.0 || Double.isNaN(function.weight()) || Double.isInfinite(function.weight())) {
            throw new ValidationException("functions." + function.name(), "weight must be positive finite double");
        }
        Variation.fromName(function.name());
    }
}
