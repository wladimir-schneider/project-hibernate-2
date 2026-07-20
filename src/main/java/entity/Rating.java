package entity;


import java.util.Arrays;

public enum Rating {
    G("G"),
    PG("PG"),
    PG13("PG-13"),
    R("R"),
    NC17("NC-17");

    private final String value;

    Rating(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static Rating fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Arrays.stream(values())
                .filter(rating -> rating.value.equals(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown rating: " + value));
    }
}
