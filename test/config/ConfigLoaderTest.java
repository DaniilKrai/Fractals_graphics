package config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class ConfigLoaderTest {
    @TempDir
    Path tempDir;

    @Test
    void usesDefaultsWhenNoInputProvided() {
        FlameConfig config = new ConfigLoader().load(new String[]{});

        assertEquals(1920, config.width());
        assertEquals(1080, config.height());
        assertEquals(5.0, config.seed());
        assertEquals(2500, config.iterationCount());
        assertEquals("result.png", config.outputPath());
        assertEquals(1, config.threads());
        assertEquals(1, config.symmetryLevel());
    }

    @Test
    void cliOverridesJsonAndDefaults() throws IOException {
        Path configPath = tempDir.resolve("config.json");
        Files.writeString(configPath, """
            {
              "size": {"width": 100, "height": 200},
              "iteration_count": 300,
              "output_path": "json.png",
              "threads": 2,
              "symmetry_level": 3,
              "seed": 7.5,
              "functions": [{"name": "swirl", "weight": 1.0}],
              "affine_params": [{"a": 1.0, "b": 0.0, "c": 0.0, "d": 0.0, "e": 1.0, "f": 0.0}]
            }
            """);

        FlameConfig config = new ConfigLoader().load(new String[]{
            "--config", configPath.toString(),
            "--width", "640",
            "-h", "480",
            "--seed", "32.123531",
            "-i", "5000",
            "-o", "cli.png",
            "-t", "4",
            "-s", "5",
            "-f", "swirl:1.0,horseshoe:0.8",
            "-ap", "0.1,0.2,0.3,0.4,0.5,0.6"
        });

        assertEquals(640, config.width());
        assertEquals(480, config.height());
        assertEquals(32.123531, config.seed());
        assertEquals(5000, config.iterationCount());
        assertEquals("cli.png", config.outputPath());
        assertEquals(4, config.threads());
        assertEquals(5, config.symmetryLevel());
        assertEquals(2, config.functions().size());
        assertEquals(1, config.affineParams().size());
    }

    @Test
    void rejectsInvalidFunctionName() {
        ValidationException exception = assertThrows(ValidationException.class,
            () -> new ConfigLoader().load(new String[]{"-f", "unknown:1.0"}));

        assertEquals("functions.unknown", exception.location());
    }

    @Test
    void rejectsNonPngOutput() {
        ValidationException exception = assertThrows(ValidationException.class,
            () -> new ConfigLoader().load(new String[]{"-o", "result.jpg"}));

        assertEquals("output_path", exception.location());
    }

    @Test
    void rejectsInvalidSymmetryLevel() {
        ValidationException exception = assertThrows(ValidationException.class,
            () -> new ConfigLoader().load(new String[]{"-s", "0"}));

        assertEquals("symmetry_level", exception.location());
    }
}
