package pharmalink.app.features.notifications.push;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;

// Centralise les regles d architecture push cote backend.
public final class PushArchitectureRules {

    public static final boolean SSE_USED_FOR_IN_APP_UPDATES = true;
    public static final boolean WEB_PUSH_USED_FOR_OUT_OF_APP_NOTIFICATIONS = true;
    public static final boolean PUSH_TRIGGERED_ONLY_BY_BUSINESS_NOTIFICATIONS = true;
    public static final boolean RECLAMATION_PUSH_DISABLED = true;

    private static final Set<Role> SUPPORTED_ROLES = Collections.unmodifiableSet(
            EnumSet.of(Role.PATIENT, Role.PHARMACIEN, Role.ASSISTANT)
    );

    private PushArchitectureRules() {
    }

    // Verifie si le role peut recevoir des pushs.
    public static boolean supportsRole(Role role) {
        return role != null && SUPPORTED_ROLES.contains(role);
    }

    // Exclut explicitement les notifications reclamation du push.
    public static boolean isPushExcludedForPharmacyNotification(TypeNotificationPharmacie type) {
        return type == TypeNotificationPharmacie.RECLAMATION;
    }
}
