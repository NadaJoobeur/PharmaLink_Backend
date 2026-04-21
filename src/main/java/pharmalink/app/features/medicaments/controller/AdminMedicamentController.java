package pharmalink.app.features.medicaments.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;
import pharmalink.app.features.medicaments.dto.AdminMedicamentResponse;
import pharmalink.app.features.medicaments.dto.AdminMedicamentStockStatus;
import pharmalink.app.features.medicaments.service.AdminMedicamentService;

// Endpoint admin de consultation des medicaments de toutes les pharmacies.
@RestController
@RequestMapping("/api/admin/medicaments")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminMedicamentController {

    private final AdminMedicamentService adminMedicamentService;

    @GetMapping
    public ResponseEntity<List<AdminMedicamentResponse>> getMedicaments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AdminMedicamentStockStatus status,
            @RequestParam(required = false) Long pharmacieId
    ) {
        return ResponseEntity.ok(
                adminMedicamentService.getMedicaments(search, status, pharmacieId)
        );
    }
}
