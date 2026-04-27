package pharmalink.app.features.pharmacy.assistants.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;

@Getter
@Setter
// Transporte le nouveau statut demande pour un assistant.
public class UpdateAssistantStatusRequest {

    @NotNull(message = "Le statut est obligatoire")
    private StatutUtilisateur statut;
}
