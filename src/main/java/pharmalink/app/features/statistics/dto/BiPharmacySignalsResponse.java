package pharmalink.app.features.statistics.dto;

// Signaux de vigilance du funnel pharmacies.
public record BiPharmacySignalsResponse(
    long invitationsExpirees,
    long approuveesNonActives,
    long attenteEnRetard,
    long maxWaitingDays
) {}
