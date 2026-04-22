package app;

import config.ConfigLoader;
import config.FlameConfig;
import config.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import render.ImageWriter;
import render.RenderException;
import render.Renderer;
import render.RendererSelector;

import java.awt.image.BufferedImage;
import java.nio.file.Path;

public final class FractalFlameApplication {
    private static final Logger LOGGER = LoggerFactory.getLogger(FractalFlameApplication.class);

    public int run(String[] args) {
        try {
            FlameConfig config = new ConfigLoader().load(args);
            LOGGER.info("Configuration is valid: {}x{}, iterations={}, threads={}, output={}",
                config.width(), config.height(), config.iterationCount(), config.threads(), config.outputPath());
            Renderer renderer = new RendererSelector().select(config);
            BufferedImage image = renderer.render(config);
            Path outputPath = Path.of(config.outputPath());
            new ImageWriter().writePng(image, outputPath);
            LOGGER.info("PNG saved successfully: {}", outputPath);
            return 0;
        } catch (ValidationException exception) {
            System.err.println("Configuration error in " + exception.location() + ": " + exception.getMessage());
            LOGGER.error("Configuration error in {}: {}", exception.location(), exception.getMessage());
            return 2;
        } catch (RenderException exception) {
            System.err.println("Render error in FractalFlameApplication: " + exception.getMessage());
            LOGGER.error("Render error", exception);
            return 3;
        } catch (RuntimeException exception) {
            System.err.println("Application error in FractalFlameApplication: " + exception.getMessage());
            LOGGER.error("Application error", exception);
            return 1;
        }
    }
}
