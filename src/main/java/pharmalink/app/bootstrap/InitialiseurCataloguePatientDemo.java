package pharmalink.app.bootstrap;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.StockMedicamentPharmacie;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.medicaments.repository.StockMedicamentPharmacieRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;

@Slf4j
@Component
@RequiredArgsConstructor
// Seeds demo catalog data so patient screens have immediate searchable content.
public class InitialiseurCataloguePatientDemo implements ApplicationRunner {

    private final PharmacieRepository pharmacieRepository;
    private final MedicamentRepository medicationRepository;
    private final StockMedicamentPharmacieRepository stockRepository;

    @Value("${app.demo.seed-enabled:true}")
    private boolean demoSeedEnabled;

    @Override
// Initializes demo pharmacies, medications, and pharmacy stock on startup.
    public void run(ApplicationArguments args) {
        if (!demoSeedEnabled) {
            log.info("Demo seed is disabled (app.demo.seed-enabled=false).");
            return;
        }

        List<Pharmacie> activePharmacies = ensureActivePharmacies();
        List<Medicament> medications = ensureMedicaments();
        ensureStocks(activePharmacies, medications);
    }

// Ensures at least a few active pharmacies exist for distance search.
    private List<Pharmacie> ensureActivePharmacies() {
        List<Pharmacie> activePharmacies = pharmacieRepository.findByStatut(StatutPharmacie.ACTIVE);
        if (!activePharmacies.isEmpty()) {
            log.info("Active pharmacies already present: {}", activePharmacies.size());
            return activePharmacies;
        }

        List<Pharmacie> candidates = List.of(
                buildPharmacy(
                        "Pharmacie Centre Ville",
                        "22110011",
                        "08:00-22:00",
                        true,
                        "12",
                        "Avenue Habib Bourguiba",
                        "Tunis",
                        1001,
                        "Tunisia",
                        36.8065,
                        10.1815,
                        "Khaled",
                        "Ben Salah",
                        "demo.pharmacy1@pharmalink.local",
                        "22110011"
                ),
                buildPharmacy(
                        "Pharmacie Lac",
                        "22330044",
                        "09:00-23:00",
                        true,
                        "45",
                        "Rue du Lac",
                        "Tunis",
                        1053,
                        "Tunisia",
                        36.8510,
                        10.2742,
                        "Ines",
                        "Mansouri",
                        "demo.pharmacy2@pharmalink.local",
                        "22330044"
                ),
                buildPharmacy(
                        "Pharmacie Ariana",
                        "22556677",
                        "08:30-21:30",
                        false,
                        "7",
                        "Rue de l'Independance",
                        "Ariana",
                        2080,
                        "Tunisia",
                        36.8625,
                        10.1956,
                        "Sami",
                        "Trabelsi",
                        "demo.pharmacy3@pharmalink.local",
                        "22556677"
                )
        );

        List<Pharmacie> toSave = candidates.stream()
                .filter(candidate -> !pharmacieRepository.existsByOwnerEmail(candidate.getOwnerEmail()))
                .toList();

        if (toSave.isEmpty()) {
            log.warn("No active pharmacy found and demo pharmacy owner emails already exist; skipping pharmacy seed.");
            return List.of();
        }

        List<Pharmacie> savedPharmacies = pharmacieRepository.saveAll(toSave);
        log.info("Seeded demo active pharmacies: {}", savedPharmacies.size());

        return savedPharmacies;
    }

// Ensures medications exist for patient medication search filters.
    private List<Medicament> ensureMedicaments() {
        if (medicationRepository.count() > 0) {
            List<Medicament> existingMedicaments = medicationRepository.findAll();
            log.info("Medicaments already present: {}", existingMedicaments.size());
            return existingMedicaments;
        }

        List<Medicament> medications = List.of(
                buildMedicament("Doliprane", "Paracetamol", FormeMedicament.COMPRIME, "1000", "mg", false),
                buildMedicament("Paracetamol Generic", "Paracetamol", FormeMedicament.COMPRIME, "500", "mg", true),
                buildMedicament("Amoxicilline Biogaran", "Amoxicilline", FormeMedicament.GELULE, "500", "mg", false),
                buildMedicament("IbuSirop", "Ibuprofene", FormeMedicament.SIROP, "100", "mg/ml", false),
                buildMedicament("Ceftriaxone Injectable", "Ceftriaxone", FormeMedicament.INJECTABLE, "1", "g", false),
                buildMedicament("Ketoprofene Gel", "Ketoprofene", FormeMedicament.POMMADE, "2.5", "%", false),
                buildMedicament("Glycerine Suppo", "Glycerine", FormeMedicament.SUPPOSITOIRE, "2", "g", false),
                buildMedicament("Smecta Poudre", "Diosmectite", FormeMedicament.POUDRE, "3", "g", false)
        );

        List<Medicament> savedMedicaments = medicationRepository.saveAll(medications);
        log.info("Seeded demo medications: {}", savedMedicaments.size());

        return savedMedicaments;
    }

// Ensures stock rows exist so pharmacy search can expose availability.
    private void ensureStocks(List<Pharmacie> activePharmacies, List<Medicament> medications) {
        if (activePharmacies.isEmpty()) {
            log.warn("Skipping stock seed because no active pharmacies are available.");
            return;
        }

        if (medications.isEmpty()) {
            log.warn("Skipping stock seed because no medications are available.");
            return;
        }

        if (stockRepository.count() > 0) {
            log.info("Pharmacy medication stock already present; skipping stock seed.");
            return;
        }

        List<StockMedicamentPharmacie> stocks = new ArrayList<>();

        for (int pharmacyIndex = 0; pharmacyIndex < activePharmacies.size(); pharmacyIndex++) {
            Pharmacie pharmacy = activePharmacies.get(pharmacyIndex);

            for (int medicationIndex = 0; medicationIndex < medications.size(); medicationIndex++) {
                Medicament medication = medications.get(medicationIndex);

                StockMedicamentPharmacie stock = new StockMedicamentPharmacie();
                stock.setPharmacie(pharmacy);
                stock.setMedicament(medication);

                int quantity = ((pharmacyIndex + 2) * (medicationIndex + 3)) % 35 + 5;
                stock.setAvailableQuantity(quantity);

                stocks.add(stock);
            }
        }

        stockRepository.saveAll(stocks);
        log.info("Seeded demo stock rows: {}", stocks.size());
    }

// Builds one medication aggregate with the fields needed by search APIs.
    private Medicament buildMedicament(
            String name,
            String dci,
            FormeMedicament form,
            String dosageAmount,
            String dosageUnit,
            boolean genericMedicament
    ) {
        Medicament medication = new Medicament();
        medication.setName(name);
        medication.setDci(dci);
        medication.setForm(form);
        medication.setDosageAmount(dosageAmount);
        medication.setDosageUnit(dosageUnit);
        medication.setGenericMedicament(genericMedicament);
        return medication;
    }

// Builds one active pharmacy entity used for demo search behavior.
    private Pharmacie buildPharmacy(
            String name,
            String phone,
            String schedule,
            boolean open,
            String buildingNumber,
            String street,
            String city,
            Integer postalCode,
            String country,
            Double latitude,
            Double longitude,
            String ownerLastName,
            String ownerFirstName,
            String ownerEmail,
            String ownerPhone
    ) {
        Pharmacie pharmacie = new Pharmacie();
        pharmacie.setNom(name);
        pharmacie.setTelephone(phone);
        pharmacie.setHoraires(schedule);
        pharmacie.setEstOuvert(open);
        pharmacie.setNumeroBatiment(buildingNumber);
        pharmacie.setRue(street);
        pharmacie.setVille(city);
        pharmacie.setCodePostal(postalCode);
        pharmacie.setPays(country);
        pharmacie.setLatitude(latitude);
        pharmacie.setLongitude(longitude);
        pharmacie.setOwnerNom(ownerLastName);
        pharmacie.setOwnerPrenom(ownerFirstName);
        pharmacie.setOwnerEmail(ownerEmail);
        pharmacie.setOwnerTelephone(ownerPhone);
        pharmacie.setStatut(StatutPharmacie.ACTIVE);
        return pharmacie;
    }
}


