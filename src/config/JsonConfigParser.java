package config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import java.util.List;
import java.io.IOException;


final class JsonConfigParser {
    private final ObjectMapper objectMapper = new ObjectMapper();

    ConfigOverride parse(Path path) {
        try {
            JsonConfig json = objectMapper.readValue(path.toFile(), JsonConfig.class);
            ConfigOverride override = new ConfigOverride();
            if (json.size != null) {
                override.width = json.size.width;
                override.height = json.size.height;
            }
            override.iterationCount = json.iterationCount;
            override.outputPath = json.outputPath;
            override.threads = json.threads;
            override.symmetryLevel = json.symmetryLevel;
            override.seed = json.seed;
            override.functions = json.functions;
            override.affineParams = json.affineParams;
            return override;
        } catch (IOException exception) {
            throw new ValidationException("JSON config " + path, exception.getMessage());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private static final class JsonConfig {
        public Size size;
        @JsonProperty("iteration_count")
        public Integer iterationCount;
        @JsonProperty("output_path")
        public String outputPath;
        public Integer threads;
        @JsonProperty("symmetry_level")
        public Integer symmetryLevel;
        public Double seed;
        public List<FunctionConfig> functions;
        @JsonProperty("affine_params")
        public List<AffineParams> affineParams;
    }

    @JsonIgnoreProperties(ignoreUnknown = false)
    private static final class Size {
        public Integer width;
        public Integer height;
    }
}
