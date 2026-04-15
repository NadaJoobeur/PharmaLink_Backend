package pharmalink.app.features.stock.service;

import java.util.List;

import pharmalink.app.features.stock.dto.StockCreateRequest;
import pharmalink.app.features.stock.dto.StockResponse;
import pharmalink.app.features.stock.dto.StockUpdateRequest;

// Contrat des cas d usage metier de gestion des stocks.
public interface StockService {

    // Ajoute un nouveau stock pour une pharmacie donnee.
    StockResponse ajouterStock(Long pharmacieId, StockCreateRequest request);

    // Liste les stocks d une pharmacie avec recherche optionnelle.
    List<StockResponse> listerStocks(Long pharmacieId, String search);

    // Liste uniquement les stocks en alerte d une pharmacie.
    List<StockResponse> listerAlertesStock(Long pharmacieId);

    // Retourne un stock precis appartenant a une pharmacie.
    StockResponse getStock(Long pharmacieId, Long stockId);

    // Met a jour un stock existant et reajuste sa reference medicament si besoin.
    StockResponse modifierStock(Long pharmacieId, Long stockId, StockUpdateRequest request);

    // Supprime un stock appartenant a une pharmacie.
    void supprimerStock(Long pharmacieId, Long stockId);
}
