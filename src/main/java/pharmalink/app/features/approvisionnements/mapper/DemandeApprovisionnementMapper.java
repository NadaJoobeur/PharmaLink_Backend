package pharmalink.app.features.approvisionnements.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.domain.approvisionnements.model.DemandeApprovisionnement;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.features.approvisionnements.dto.DemandeApprovisionnementResponse;

@Component
// Converts supply-request entities to API payloads.
public class DemandeApprovisionnementMapper {

    public DemandeApprovisionnementResponse toResponse(DemandeApprovisionnement demande) {
        Patient patient = demande.getPatient();
        Pharmacie pharmacie = demande.getPharmacie();
        Medicament medicament = demande.getMedicament();

        return DemandeApprovisionnementResponse.builder()
                .id(demande.getId())
                .patientId(patient != null ? patient.getId() : null)
                .patientNom(patient != null ? patient.getNom() : null)
                .patientPrenom(patient != null ? patient.getPrenom() : null)
                .pharmacieId(pharmacie != null ? pharmacie.getId() : null)
                .pharmacieNom(pharmacie != null ? pharmacie.getNom() : null)
                .medicamentId(medicament != null ? medicament.getId() : null)
                .nomMedicament(resolveNomMedicament(demande))
                .formePharmaceutique(resolveFormePharmaceutique(demande))
                .dose(resolveDose(demande))
                .unite(resolveUnite(demande))
                .ordonnanceId(demande.getOrdonnance() != null ? demande.getOrdonnance().getId() : null)
                .ordonnanceImageUrl(demande.getOrdonnance() != null ? demande.getOrdonnance().getImageUrl() : null)
                .statut(demande.getStatut().name().toLowerCase())
                .message(demande.getMessage())
                .notePharmacien(demande.getNotePharmacien())
                .delaiEstime(demande.getDelaiEstime())
                .createdAt(demande.getCreatedAt())
                .updatedAt(demande.getUpdatedAt())
                .build();
    }

    private String resolveNomMedicament(DemandeApprovisionnement demande) {
        if (demande.getMedicament() != null) {
            return demande.getMedicament().getNomCommercial();
        }
        return demande.getNomMedicamentLibre();
    }

    private String resolveFormePharmaceutique(DemandeApprovisionnement demande) {
        if (demande.getMedicament() != null) {
            return toFormeLabel(demande.getMedicament().getForme());
        }
        return demande.getFormePharmaceutique();
    }

    private String resolveDose(DemandeApprovisionnement demande) {
        if (demande.getMedicament() != null) {
            return demande.getMedicament().getDosage();
        }
        return demande.getDose();
    }

    private String resolveUnite(DemandeApprovisionnement demande) {
        if (demande.getMedicament() != null) {
            return demande.getMedicament().getUniteDosage();
        }
        return demande.getUnite();
    }

    private String toFormeLabel(FormeMedicament forme) {
        if (forme == null) {
            return null;
        }

        return switch (forme) {
            case COMPRIME -> "Comprime";
            case GELULE -> "Gelule";
            case SIROP -> "Sirop";
            case INJECTABLE -> "Injectable";
            case POMMADE -> "Pommade";
            case SUPPOSITOIRE -> "Suppositoire";
            case POUDRE -> "Poudre";
        };
    }
}