package pharmalink.app.modules.pharmacie.model;

public enum StatutPharmacie {
    EN_ATTENTE,   // demande soumise, pas encore traitée
    VALIDEE,      // admin a validé → compte pharmacien créé
    REFUSEE,      // admin a refusé → motifRefus renseigné
    SUSPENDUE     // pharmacie désactivée temporairement
}

