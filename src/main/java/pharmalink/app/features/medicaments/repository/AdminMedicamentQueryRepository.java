package pharmalink.app.features.medicaments.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import pharmalink.app.features.medicaments.dto.AdminMedicamentStockStatus;

// Requete de lecture globale admin des medicaments en stock.
@Repository
public class AdminMedicamentQueryRepository {

    private final EntityManager entityManager;

    public AdminMedicamentQueryRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public List<AdminMedicamentView> search(
            String search,
            AdminMedicamentStockStatus status,
            Long pharmacieId
    ) {
        String normalizedSearch = normalize(search);

        StringBuilder jpql = new StringBuilder("""
                select new pharmalink.app.features.medicaments.repository.AdminMedicamentView(
                    s.id,
                    p.id,
                    p.nom,
                    p.ville,
                    m.id,
                    m.nomCommercial,
                    m.dci,
                    m.dosage,
                    m.uniteDosage,
                    m.forme,
                    m.laboratoire,
                    s.quantite,
                    s.prixVente,
                    s.seuilAlerte,
                    s.dateMaj
                )
                from Stock s
                join s.pharmacie p
                join s.medicament m
                where 1 = 1
                """);

        if (pharmacieId != null) {
            jpql.append(" and p.id = :pharmacieId");
        }

        if (normalizedSearch != null) {
            jpql.append("""
                     and (
                        lower(m.nomCommercial) like :search
                        or lower(m.dci) like :search
                        or lower(m.laboratoire) like :search
                        or lower(m.dosage) like :search
                        or lower(p.nom) like :search
                     )
                    """);
        }

        if (status != null) {
            switch (status) {
                case RUPTURE -> jpql.append(" and s.quantite = 0");
                case FAIBLE -> jpql.append(" and s.quantite > 0 and s.quantite < s.seuilAlerte");
                case DISPONIBLE -> jpql.append(" and s.quantite > 0 and s.quantite >= s.seuilAlerte");
            }
        }

        jpql.append(" order by s.dateMaj desc");

        TypedQuery<AdminMedicamentView> query = entityManager.createQuery(
                jpql.toString(),
                AdminMedicamentView.class
        );

        if (pharmacieId != null) {
            query.setParameter("pharmacieId", pharmacieId);
        }

        if (normalizedSearch != null) {
            query.setParameter("search", "%" + normalizedSearch + "%");
        }

        return query.getResultList();
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim().toLowerCase();
    }
}
