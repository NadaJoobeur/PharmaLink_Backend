package pharmalink.app.domain.notifications.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.pharmacies.model.Pharmacie;

@Entity
@Table(name = "notifications_pharmacie")
@Getter
@Setter
@NoArgsConstructor
// Stores one notification shared by all staff members of a pharmacy.
public class NotificationPharmacie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacie_id", nullable = false)
    private Pharmacie pharmacie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TypeNotificationPharmacie type;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1500)
    private String message;

    @Column(length = 3000)
    private String details;

    @Column(nullable = false)
    private Boolean read = false;

    // Source entity identifier — stockId or reservationId depending on type.
    @Column(name = "reference_id")
    private Long referenceId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    private void prePersist() { this.createdAt = LocalDateTime.now(); }
}