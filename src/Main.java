
import app.FractalFlameApplication;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        int exitCode = new FractalFlameApplication().run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }
}
