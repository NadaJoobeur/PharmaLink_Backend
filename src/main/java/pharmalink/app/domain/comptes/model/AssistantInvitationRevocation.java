package pharmalink.app.domain.comptes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "assistant_invitation_revocations")
@Getter
@Setter
@NoArgsConstructor
// Memorise la revocation d une invitation assistant pour invalider les anciens liens d activation.
public class AssistantInvitationRevocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String email;

    @Column(name = "pharmacie_id", nullable = false)
    private Long pharmacieId;

    @Column(nullable = false)
    private LocalDateTime revokedAt;

    public AssistantInvitationRevocation(String email, Long pharmacieId, LocalDateTime revokedAt) {
        this.email = email;
        this.pharmacieId = pharmacieId;
        this.revokedAt = revokedAt;
    }

    @PrePersist
    private void prePersist() {
        if (this.revokedAt == null) {
            this.revokedAt = LocalDateTime.now();
        }
    }
}
