package pharmalink.app.features.medicaments.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import pharmalink.app.features.medicaments.dto.AdminMedicamentResponse;
import pharmalink.app.features.medicaments.dto.AdminMedicamentStockStatus;
import pharmalink.app.features.medicaments.repository.AdminMedicamentQueryRepository;
import pharmalink.app.features.medicaments.repository.AdminMedicamentView;

// Service de lecture admin des medicaments toutes pharmacies confondues.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminMedicamentServiceImpl implements AdminMedicamentService {

    private final AdminMedicamentQueryRepository adminMedicamentQueryRepository;

    @Override
    public List<AdminMedicamentResponse> getMedicaments(
            String search,
            AdminMedicamentStockStatus status,
            Long pharmacieId
    ) {
        return adminMedicamentQueryRepository.search(search, status, pharmacieId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private AdminMedicamentResponse toResponse(AdminMedicamentView view) {
        return new AdminMedicamentResponse(
                view.stockId(),
                view.pharmacieId(),
                view.pharmacieNom(),
                view.pharmacieVille(),
                view.medicamentId(),
                view.nomCommercial(),
                view.dci(),
                view.dosage(),
                view.dosageUnit(),
                view.forme(),
                view.laboratoire(),
                view.quantite(),
                view.prixVente(),
                view.seuilAlerte(),
                resolveStatus(view.quantite(), view.seuilAlerte()),
                view.dateMaj()
        );
    }

    private AdminMedicamentStockStatus resolveStatus(Integer quantite, Integer seuilAlerte) {
        int safeQuantite = quantite == null ? 0 : quantite;
        int safeSeuilAlerte = seuilAlerte == null ? 0 : seuilAlerte;

        if (safeQuantite <= 0) {
            return AdminMedicamentStockStatus.RUPTURE;
        }

        if (safeQuantite < safeSeuilAlerte) {
            return AdminMedicamentStockStatus.FAIBLE;
        }

        return AdminMedicamentStockStatus.DISPONIBLE;
    }
}
