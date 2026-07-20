package entity;


import java.util.Arrays;

public enum Features {
    TRAILERS("Trailers"),
    COMMENTARIES("Commentaries"),
    DELETED_SCENES("Deleted Scenes"),
    BEHIND_THE_SCENES("Behind the Scenes");

    private final String value;

    Features(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static Features fromValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Arrays.stream(values())
                .filter(feature -> feature.value.equals(value))
                .findFirst()
                .orElse(null);
    }
}
