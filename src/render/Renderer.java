package render;

import config.FlameConfig;

import java.awt.image.BufferedImage;

public interface Renderer {
    BufferedImage render(FlameConfig config);
}
