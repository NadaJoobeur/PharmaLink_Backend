package pharmalink.app.domain.accounts.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Converter
// Convertit les permissions assistant entre la base et le modele applicatif.
public class PermissionAssistantConverter implements AttributeConverter<Set<PermissionAssistant>, String> {

    @Override
// Serialize les permissions assistant pour leur stockage en base.
    public String convertToDatabaseColumn(Set<PermissionAssistant> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }

        // Convertit le set Java en chaÃ®ne CSV stockÃ©e en base.
        return attribute.stream()
                .filter(Objects::nonNull)
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(","));
    }

    @Override
// Reconstruit l'ensemble des permissions assistant depuis la base.
    public Set<PermissionAssistant> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return EnumSet.noneOf(PermissionAssistant.class);
        }

        return Arrays.stream(dbData.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .map(PermissionAssistant::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(PermissionAssistant.class)));
    }
}
