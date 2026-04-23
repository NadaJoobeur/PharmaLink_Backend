package pharmalink.app.features.stock.mapper;

import org.springframework.stereotype.Component;

import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.features.stock.dto.StockResponse;

// Mapper convertissant l entite Stock en reponse exploitable par l API.
@Component
public class StockMapper {

    // Transforme un stock et son medicament associe en DTO de reponse.
    public StockResponse toResponse(Stock stock) {
        return new StockResponse(
                stock.getId(),
                stock.getPharmacie().getId(),
                stock.getMedicament().getId(),
                stock.getMedicament().getNomCommercial(),
                stock.getMedicament().getDci(),
                stock.getMedicament().getDosage(),
                stock.getMedicament().getUniteDosage(),
                stock.getMedicament().getForme(),
                stock.getMedicament().getLaboratoire(),
                stock.getQuantite(),
                stock.getPrixVente(),
                stock.getSeuilAlerte(),
                stock.getDateMaj()
        );
    }
}
