package pharmalink.app.domain.notifications.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.comptes.model.Utilisateur;

@Entity
@Table(name = "notifications_utilisateurs")
@Getter
@Setter
@NoArgsConstructor
// Stores one notification delivered to any authenticated account.
public class NotificationUtilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1500)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeNotification type = TypeNotification.INFO;

    @Column(nullable = false)
    private Boolean read = false;

    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    // Initializes delivery timestamp before insertion.
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
