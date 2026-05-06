package pharmalink.app.domain.systemRules.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.domain.comptes.model.Admin;

import java.time.LocalDateTime;

// Represente la configuration globale de recherche des pharmacies.
@Entity
@Table(name = "regles_systeme")
@Getter
@Setter
@NoArgsConstructor
public class RegleSysteme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer minRayonKm;

    @Column(nullable = false)
    private Integer maxRayonKm;

    @Column(nullable = false)
    private Integer limiteResultatsPharmacies;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_admin_id")
    private Admin createdByAdmin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by_admin_id")
    private Admin updatedByAdmin;

    @Column(nullable = false, updatable = false)
    private LocalDateTime dateCreation;

    @Column(nullable = false)
    private LocalDateTime dateMiseAJour;

    // Initialise les dates lors de la creation.
    @PrePersist
    private void prePersist() {
        this.dateCreation = LocalDateTime.now();
        this.dateMiseAJour = LocalDateTime.now();
    }

    // Met a jour la date de modification.
    @PreUpdate
    private void preUpdate() {
        this.dateMiseAJour = LocalDateTime.now();
    }
}
