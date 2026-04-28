package pharmalink.app.features.notifications.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.domain.notifications.model.NotificationPharmacie;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.notifications.repository.NotificationPharmacieRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;

@Service
@RequiredArgsConstructor
// Creates and persists pharmacy notifications — called internally by reservation and stock services.
public class NotificationPharmacieServiceImpl implements NotificationPharmacieService {

    private final NotificationPharmacieRepository repository;

    @Override
    @Transactional
// Creates a notification without detail — shorthand for simple events.
    public void creerNotification(Pharmacie pharmacie, TypeNotificationPharmacie type,
                                   String title, String message) {
        creerNotification(pharmacie, type, title, message, null, null);
    }

    @Override
    @Transactional
// Creates and persists a full pharmacy notification within the caller's transaction.
    public void creerNotification(Pharmacie pharmacie, TypeNotificationPharmacie type,
                                   String title, String message, String details, Long referenceId) {
        NotificationPharmacie notif = new NotificationPharmacie();
        notif.setPharmacie(pharmacie);
        notif.setType(type);
        notif.setTitle(title);
        notif.setMessage(message);
        notif.setDetails(details);
        notif.setRead(false);
        notif.setReferenceId(referenceId);
        repository.save(notif);
    }
}