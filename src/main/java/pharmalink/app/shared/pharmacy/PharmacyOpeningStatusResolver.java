package pharmalink.app.shared.pharmacy;

import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import org.springframework.stereotype.Component;

// Resolves whether a pharmacy should be displayed as open based on its schedule string.
@Component
public class PharmacyOpeningStatusResolver {

    private static final ZoneId PHARMACY_ZONE = ZoneId.of("Africa/Tunis");

    public boolean isOpenNow(String horaires) {
        if (horaires == null || horaires.isBlank()) {
            return false;
        }

        String[] parts = horaires.trim().split("\\s*-\\s*");
        if (parts.length != 2) {
            return false;
        }

        try {
            LocalTime openingTime = LocalTime.parse(parts[0].trim());
            LocalTime closingTime = LocalTime.parse(parts[1].trim());
            LocalTime now = LocalTime.now(PHARMACY_ZONE);

            if (openingTime.equals(closingTime)) {
                return true;
            }

            if (closingTime.isAfter(openingTime)) {
                return !now.isBefore(openingTime) && now.isBefore(closingTime);
            }

            return !now.isBefore(openingTime) || now.isBefore(closingTime);
        } catch (DateTimeParseException exception) {
            return false;
        }
    }
}
