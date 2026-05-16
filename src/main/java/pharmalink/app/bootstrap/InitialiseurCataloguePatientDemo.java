package pharmalink.app.bootstrap;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.domain.stocks.model.Stock;
import pharmalink.app.domain.stocks.repository.StockRepository;
import java.math.BigDecimal;


@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.demo", name = "seed-enabled", havingValue = "true", matchIfMissing = false)
// Seeds demo catalog data so patient screens have immediate searchable content.
public class InitialiseurCataloguePatientDemo implements ApplicationRunner {

    private final PharmacieRepository pharmacieRepository;
    private final MedicamentRepository medicationRepository;
    private final StockRepository stockRepository;

    @Override
// Initializes demo pharmacies, medications, and pharmacy stock on startup.
    public void run(ApplicationArguments args) {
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
                        "Carthage",
                        1001,
                        "Tunisia",
                        36.8400,
                        10.3100,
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
                        "Carthage",
                        1053,
                        "Tunisia",
                        36.8550,
                        10.3400,
                        "Ines",
                        "Mansouri",
                        "demo.pharmacy2@pharmalink.local",
                        "22330044"
                ),
                buildPharmacy(
                        "Pharmacie Ariana",
                        "22556677",
                        "08:30-21:30",
                        true,
                        "7",
                        "Rue de l'Independance",
                        "Carthage",
                        2080,
                        "Tunisia",
                        36.8700,
                        10.3000,
                        "Sami",
                        "Trabelsi",
                        "demo.pharmacy3@pharmalink.local",
                        "22556677"
                ),
                buildPharmacy(
                        "Pharmacie Al Aziz",
                        "22778899",
                        "07:30-23:30",
                        true,
                        "89",
                        "Rue Ali Belhouane",
                        "Carthage",
                        1002,
                        "Tunisia",
                        36.8300,
                        10.3500,
                        "Ahmed",
                        "Bennour",
                        "demo.pharmacy4@pharmalink.local",
                        "22778899"
                ),
                buildPharmacy(
                        "Pharmacie Santé Plus",
                        "22445566",
                        "08:00-20:00",
                        true,
                        "23",
                        "Avenue 7 Novembre",
                        "Carthage",
                        1005,
                        "Tunisia",
                        36.8650,
                        10.3200,
                        "Fatima",
                        "Gharbi",
                        "demo.pharmacy5@pharmalink.local",
                        "22445566"
                ),
                buildPharmacy(
                        "Pharmacie Bab Souika",
                        "22661122",
                        "09:00-21:00",
                        true,
                        "56",
                        "Rue Bab Souika",
                        "Carthage",
                        1006,
                        "Tunisia",
                        36.8750,
                        10.3400,
                        "Noureddine",
                        "Trigui",
                        "demo.pharmacy6@pharmalink.local",
                        "22661122"
                ),
                buildPharmacy(
                        "Pharmacie Menzah",
                        "22993344",
                        "08:30-22:00",
                        true,
                        "34",
                        "Rue de Menzah",
                        "Carthage",
                        1080,
                        "Tunisia",
                        36.8500,
                        10.2900,
                        "Leila",
                        "Romdhani",
                        "demo.pharmacy7@pharmalink.local",
                        "22993344"
                ),
                buildPharmacy(
                        "Pharmacie Djerba",
                        "73550234",
                        "08:00-20:30",
                        true,
                        "15",
                        "Avenue de Carthage",
                        "Carthage",
                        1087,
                        "Tunisia",
                        36.8400,
                        10.3350,
                        "Rachid",
                        "Kaabachi",
                        "demo.pharmacy8@pharmalink.local",
                        "73550234"
                ),
                buildPharmacy(
                        "Pharmacie Presqu'île",
                        "74122456",
                        "07:30-22:00",
                        true,
                        "78",
                        "Rue de la Presqu'île",
                        "Carthage",
                        1088,
                        "Tunisia",
                        36.8550,
                        10.3050,
                        "Salem",
                        "Ayedi",
                        "demo.pharmacy9@pharmalink.local",
                        "74122456"
                ),
                buildPharmacy(
                        "Pharmacie Byrsa",
                        "73313131",
                        "08:00-21:00",
                        true,
                        "42",
                        "Rue Byrsa",
                        "Carthage",
                        1089,
                        "Tunisia",
                        36.8650,
                        10.3500,
                        "Mohamed",
                        "Haruni",
                        "demo.pharmacy10@pharmalink.local",
                        "73313131"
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
                buildMedicament("Doliprane", "Paracetamol", FormeMedicament.COMPRIME, "1000", "mg"),
                buildMedicament("Paracetamol Generic", "Paracetamol", FormeMedicament.COMPRIME, "500", "mg"),
                buildMedicament("Amoxicilline Biogaran", "Amoxicilline", FormeMedicament.GELULE, "500", "mg"),
                buildMedicament("IbuSirop", "Ibuprofene", FormeMedicament.SIROP, "100", "mg/ml"),
                buildMedicament("Ceftriaxone Injectable", "Ceftriaxone", FormeMedicament.INJECTABLE, "1", "g"),
                buildMedicament("Ketoprofene Gel", "Ketoprofene", FormeMedicament.POMMADE, "2.5", "%"),
                buildMedicament("Glycerine Suppo", "Glycerine", FormeMedicament.SUPPOSITOIRE, "2", "g"),
                buildMedicament("Smecta Poudre", "Diosmectite", FormeMedicament.POUDRE, "3", "g"),
                buildMedicament("Azithromycine Générique", "Azithromycine", FormeMedicament.COMPRIME, "500", "mg"),
                buildMedicament("Augmentin Forte", "Amoxicilline + Acide Clavulanique", FormeMedicament.COMPRIME, "875", "mg"),
                buildMedicament("Ciprofloxacine Sandoz", "Ciprofloxacine", FormeMedicament.COMPRIME, "500", "mg"),
                buildMedicament("Metformine", "Metformine", FormeMedicament.COMPRIME, "850", "mg"),
                buildMedicament("Lisinopril", "Lisinopril", FormeMedicament.COMPRIME, "5", "mg"),
                buildMedicament("Atorvastatine", "Atorvastatine", FormeMedicament.COMPRIME, "20", "mg"),
                buildMedicament("Oméprazole Biogaran", "Oméprazole", FormeMedicament.GELULE, "20", "mg"),
                buildMedicament("Ranitidine", "Ranitidine", FormeMedicament.COMPRIME, "150", "mg"),
                buildMedicament("Loratadine", "Loratadine", FormeMedicament.COMPRIME, "10", "mg"),
                buildMedicament("Diphenhydramine", "Diphénhydramine", FormeMedicament.SIROP, "12.5", "mg/5ml"),
                buildMedicament("Salbutamol Spray", "Salbutamol", FormeMedicament.INJECTABLE, "100", "mcg"),
                buildMedicament("Fluconazole", "Fluconazole", FormeMedicament.GELULE, "150", "mg"),
                buildMedicament("Clotrimazole Crème", "Clotrimazole", FormeMedicament.POMMADE, "1", "%"),
                buildMedicament("Vitamine C 1000", "Acide Ascorbique", FormeMedicament.COMPRIME, "1000", "mg"),
                buildMedicament("Vitamine D3", "Cholécalciférol", FormeMedicament.GELULE, "1000", "UI"),
                buildMedicament("Fer Sirop", "Fer", FormeMedicament.SIROP, "15", "mg/ml"),
                buildMedicament("Calcium Magnésium", "Calcium Carbonate", FormeMedicament.COMPRIME, "500", "mg")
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

        List<Stock> stocks = new ArrayList<>();

        for (int pharmacyIndex = 0; pharmacyIndex < activePharmacies.size(); pharmacyIndex++) {
            Pharmacie pharmacy = activePharmacies.get(pharmacyIndex);

            for (int medicationIndex = 0; medicationIndex < medications.size(); medicationIndex++) {
                Medicament medication = medications.get(medicationIndex);

                Stock stock = new Stock();
                stock.setPharmacie(pharmacy);
                stock.setMedicament(medication);

                int quantity = ((pharmacyIndex + 2) * (medicationIndex + 3)) % 35 + 5;
                stock.setQuantite(quantity);

                BigDecimal price = BigDecimal.valueOf(3.500 + medicationIndex + (pharmacyIndex * 0.750));
                stock.setPrixVente(price);

                stock.setSeuilAlerte(5);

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
            String dosageUnit
    ) {
        Medicament medication = new Medicament();
        medication.setNomCommercial(name);
        medication.setDci(dci);
        medication.setForme(form);
        medication.setDosage(dosageAmount);
        medication.setUniteDosage(dosageUnit);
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


