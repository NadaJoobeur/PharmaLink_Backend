package pharmalink.app.features.adminUsers.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

// Porte les champs minimaux pour creer une nouvelle pharmacie avec son pharmacien.
@Getter
@Setter
public class CreateManagedPharmacienWithNewPharmacyRequest extends AbstractAdminUserCreateRequest {

    @NotBlank(message = "Le nom de la pharmacie est obligatoire")
    private String pharmacyName;
}
