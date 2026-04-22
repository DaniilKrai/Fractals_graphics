package render;

import config.FlameConfig;

public final class RendererSelector {
    public Renderer select(FlameConfig config) {
        if (config.threads() == 1) {
            return new SingleThreadRenderer();
        }
        return new MultiThreadRenderer();
    }
}
