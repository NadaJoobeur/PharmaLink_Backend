package pharmalink.app.features.stock.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import pharmalink.app.features.stock.dto.StockCreateRequest;
import pharmalink.app.features.stock.dto.StockResponse;
import pharmalink.app.features.stock.dto.StockUpdateRequest;
import pharmalink.app.features.stock.service.StockService;

// Controller REST exposant les endpoints de gestion des stocks d une pharmacie.
@RestController
@RequestMapping("/api/pharmacies/{pharmacieId}/stocks")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;

    // Retourne la liste des stocks d une pharmacie autorisee avec recherche optionnelle.
    @GetMapping
    @PreAuthorize("@pharmacyFeatureAuthorizationService.canAccessFeature(authentication, #pharmacieId, T(pharmalink.app.domain.accounts.model.PermissionAssistant).STOCK)")
    public ResponseEntity<List<StockResponse>> listerStocks(
            @PathVariable Long pharmacieId,
            @RequestParam(required = false) String search
    ) {
        return ResponseEntity.ok(stockService.listerStocks(pharmacieId, search));
    }

    // Retourne uniquement les stocks en alerte d une pharmacie autorisee.
    @GetMapping("/alerts")
    @PreAuthorize("@pharmacyFeatureAuthorizationService.canAccessFeature(authentication, #pharmacieId, T(pharmalink.app.domain.accounts.model.PermissionAssistant).STOCK)")
    public ResponseEntity<List<StockResponse>> listerAlertesStock(@PathVariable Long pharmacieId) {
        return ResponseEntity.ok(stockService.listerAlertesStock(pharmacieId));
    }

    // Cree un nouveau stock pour une pharmacie autorisee.
    @PostMapping
    @PreAuthorize("@pharmacyFeatureAuthorizationService.canAccessFeature(authentication, #pharmacieId, T(pharmalink.app.domain.accounts.model.PermissionAssistant).STOCK)")
    public ResponseEntity<StockResponse> ajouterStock(
            @PathVariable Long pharmacieId,
            @Valid @RequestBody StockCreateRequest request
    ) {
        StockResponse response = stockService.ajouterStock(pharmacieId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Retourne le detail d un stock precis pour une pharmacie autorisee.
    @GetMapping("/{stockId}")
    @PreAuthorize("@pharmacyFeatureAuthorizationService.canAccessFeature(authentication, #pharmacieId, T(pharmalink.app.domain.accounts.model.PermissionAssistant).STOCK)")
    public ResponseEntity<StockResponse> getStock(
            @PathVariable Long pharmacieId,
            @PathVariable Long stockId
    ) {
        return ResponseEntity.ok(stockService.getStock(pharmacieId, stockId));
    }

    // Met a jour un stock existant pour une pharmacie autorisee.
    @PutMapping("/{stockId}")
    @PreAuthorize("@pharmacyFeatureAuthorizationService.canAccessFeature(authentication, #pharmacieId, T(pharmalink.app.domain.accounts.model.PermissionAssistant).STOCK)")
    public ResponseEntity<StockResponse> modifierStock(
            @PathVariable Long pharmacieId,
            @PathVariable Long stockId,
            @Valid @RequestBody StockUpdateRequest request
    ) {
        return ResponseEntity.ok(stockService.modifierStock(pharmacieId, stockId, request));
    }

    // Supprime un stock existant pour une pharmacie autorisee.
    @DeleteMapping("/{stockId}")
    @PreAuthorize("@pharmacyFeatureAuthorizationService.canAccessFeature(authentication, #pharmacieId, T(pharmalink.app.domain.accounts.model.PermissionAssistant).STOCK)")
    public ResponseEntity<Void> supprimerStock(
            @PathVariable Long pharmacieId,
            @PathVariable Long stockId
    ) {
        stockService.supprimerStock(pharmacieId, stockId);
        return ResponseEntity.noContent().build();
    }
}
