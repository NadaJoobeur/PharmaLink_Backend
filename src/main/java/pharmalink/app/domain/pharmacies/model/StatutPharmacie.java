package pharmalink.app.domain.pharmacies.model;

// Ce fichier dÃ©finit les statuts mÃ©tier d'une pharmacie.
// Il sÃ©pare l'approbation admin de l'activation rÃ©elle du compte pharmacien.
public enum StatutPharmacie {
    EN_ATTENTE,   // demande soumise, pas encore traitÃ©e
    APPROUVEE,    // approuvÃ©e par admin, lien envoyÃ©, pharmacien pas encore inscrit
    ACTIVE,       // pharmacien inscrit, pharmacie opÃ©rationnelle
    REFUSEE,      // demande rejetÃ©e par admin
    SUSPENDUE     // pharmacie suspendue aprÃ¨s activation
}
