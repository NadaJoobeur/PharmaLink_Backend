package pharmalink.app.features.users.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.features.pharmacies.model.Pharmacie;

@Entity
@Table(name = "employes_pharmacie")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
// Porte les informations communes aux employes rattaches a une pharmacie.
public abstract class EmployePharmacie extends Utilisateur {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pharmacie_id", nullable = false)
    private Pharmacie pharmacie;
}
