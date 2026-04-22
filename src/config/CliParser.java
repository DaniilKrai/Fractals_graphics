package config;

import java.util.ArrayList;
import java.util.List;

final class CliParser {
    CliParseResult parse(String[] args) {
        ConfigOverride override = new ConfigOverride();
        String configPath = null;

        for (int index = 0; index < args.length; index++) {
            String arg = args[index];
            String value = valueOf(args, ++index, arg);

            switch (arg) {
                case "-w", "--width" -> override.width = parseInt(value, arg);
                case "-h", "--height" -> override.height = parseInt(value, arg);
                case "--seed" -> override.seed = parseDouble(value, arg);
                case "-i", "--iteration-count" -> override.iterationCount = parseInt(value, arg);
                case "-o", "--output-path" -> override.outputPath = value;
                case "-t", "--threads" -> override.threads = parseInt(value, arg);
                case "-s", "--symmetry-level" -> override.symmetryLevel = parseInt(value, arg);
                case "-ap", "--affine-params" -> override.affineParams = parseAffineParams(value);
                case "-f", "--functions" -> override.functions = parseFunctions(value);
                case "--config" -> configPath = value;
                default -> throw new ValidationException("CLI argument " + arg, "unknown parameter");
            }
        }

        return new CliParseResult(override, configPath);
    }

    private static String valueOf(String[] args, int index, String arg) {
        if (index >= args.length) {
            throw new ValidationException("CLI argument " + arg, "missing value");
        }
        return args[index];
    }

    private static int parseInt(String value, String location) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new ValidationException("CLI argument " + location, "expected integer, got '" + value + "'");
        }
    }

    private static double parseDouble(String value, String location) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException exception) {
            throw new ValidationException("CLI argument " + location, "expected double, got '" + value + "'");
        }
    }

    private static List<AffineParams> parseAffineParams(String value) {
        List<AffineParams> result = new ArrayList<>();
        for (String item : value.split("/")) {
            String[] parts = item.split(",");
            if (parts.length != 6) {
                throw new ValidationException("CLI argument --affine-params", "each affine entry must contain 6 numbers");
            }
            result.add(new AffineParams(
                parseDouble(parts[0], "--affine-params"),
                parseDouble(parts[1], "--affine-params"),
                parseDouble(parts[2], "--affine-params"),
                parseDouble(parts[3], "--affine-params"),
                parseDouble(parts[4], "--affine-params"),
                parseDouble(parts[5], "--affine-params")
            ));
        }
        return result;
    }

    private static List<FunctionConfig> parseFunctions(String value) {
        List<FunctionConfig> result = new ArrayList<>();
        for (String item : value.split(",")) {
            String[] parts = item.split(":");
            if (parts.length != 2) {
                throw new ValidationException("CLI argument --functions", "expected format <name>:<weight>");
            }
            result.add(new FunctionConfig(parts[0], parseDouble(parts[1], "--functions")));
        }
        return result;
    }
}
