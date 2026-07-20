package converter;

import entity.Features;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

@Converter
public class FeaturesConverter implements AttributeConverter<Set<Features>, String> {
    @Override
    public String convertToDatabaseColumn(Set<Features> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return null;
        }
        return attribute.stream()
                .map(Features::getValue)
                .collect(Collectors.joining(","));
    }

    @Override
    public Set<Features> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return EnumSet.noneOf(Features.class);
        }
        Set<Features> result = Arrays.stream(dbData.split(","))
                .map(String::trim)
                .map(Features::fromValue)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Features.class)));
        return result;
    }
}
