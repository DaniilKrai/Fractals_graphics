package config;

public final class ValidationException extends RuntimeException {
    private final String location;

    public ValidationException(String location, String message) {
        super(message);
        this.location = location;
    }

    public String location() {
        return location;
    }
}
