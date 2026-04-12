package pharmalink.app.modules.assistant.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Converter
public class PermissionAssistantConverter implements AttributeConverter<Set<PermissionAssistant>, String> {

    @Override
    public String convertToDatabaseColumn(Set<PermissionAssistant> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }

        // Convertit le set Java en chaîne CSV stockée en base.
        return attribute.stream()
                .filter(Objects::nonNull)
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(","));
    }

    @Override
    public Set<PermissionAssistant> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return EnumSet.noneOf(PermissionAssistant.class);
        }

        // Reconstruit le set Java à partir de la valeur lue en base.
        return Arrays.stream(dbData.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(PermissionAssistant::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(PermissionAssistant.class)));
    }
}
