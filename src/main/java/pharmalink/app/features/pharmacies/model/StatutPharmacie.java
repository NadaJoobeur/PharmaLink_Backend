package pharmalink.app.features.pharmacies.model;

// Ce fichier définit les statuts métier d'une pharmacie.
// Il sépare l'approbation admin de l'activation réelle du compte pharmacien.
public enum StatutPharmacie {
    EN_ATTENTE,   // demande soumise, pas encore traitée
    APPROUVEE,    // approuvée par admin, lien envoyé, pharmacien pas encore inscrit
    ACTIVE,       // pharmacien inscrit, pharmacie opérationnelle
    REFUSEE,      // demande rejetée par admin
    SUSPENDUE     // pharmacie suspendue après activation
}
