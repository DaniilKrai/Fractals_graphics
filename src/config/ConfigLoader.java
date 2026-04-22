package config;

import java.nio.file.Path;

public final class ConfigLoader {
    public FlameConfig load(String[] args) {
        CliParseResult cli = new CliParser().parse(args);
        ConfigOverride json = cli.configPath() == null ? null : new JsonConfigParser().parse(Path.of(cli.configPath()));
        FlameConfig config = ConfigOverride.merge(ConfigDefaults.flameConfig(), json, cli.override());
        new ConfigValidator().validate(config);
        return config;
    }
}
