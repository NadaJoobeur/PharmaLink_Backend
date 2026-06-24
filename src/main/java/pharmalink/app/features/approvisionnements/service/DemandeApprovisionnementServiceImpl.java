package pharmalink.app.features.approvisionnements.service;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.approvisionnements.model.DemandeApprovisionnement;
import pharmalink.app.domain.approvisionnements.model.StatutDemande;
import pharmalink.app.domain.approvisionnements.repository.DemandeApprovisionnementRepository;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.EmployePharmacie;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.medicaments.model.FormeMedicament;
import pharmalink.app.domain.medicaments.model.Medicament;
import pharmalink.app.domain.medicaments.repository.MedicamentRepository;
import pharmalink.app.domain.notifications.model.TypeNotificationPharmacie;
import pharmalink.app.domain.ordonnances.model.Ordonnance;
import pharmalink.app.domain.ordonnances.repository.OrdonnanceRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.approvisionnements.dto.CreerDemandeApprovisionnementRequest;
import pharmalink.app.features.approvisionnements.dto.DemandeApprovisionnementResponse;
import pharmalink.app.features.approvisionnements.dto.TraiterDemandeApprovisionnementRequest;
import pharmalink.app.features.approvisionnements.mapper.DemandeApprovisionnementMapper;
import pharmalink.app.features.notifications.service.NotificationPharmacieService;
import pharmalink.app.features.notifications.service.PatientNotificationWriter;
import pharmalink.app.security.CurrentUserService;

@Service
@RequiredArgsConstructor
// Implements the patient and pharmacy workflow for supply requests.
public class DemandeApprovisionnementServiceImpl implements DemandeApprovisionnementService {

    private static final List<StatutDemande> STATUTS_ACTIFS =
            List.of(StatutDemande.EN_ATTENTE, StatutDemande.ACCEPTEE, StatutDemande.DISPONIBLE);

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    private final DemandeApprovisionnementRepository demandeRepository;
    private final PharmacieRepository pharmacieRepository;
    private final MedicamentRepository medicamentRepository;
    private final OrdonnanceRepository ordonnanceRepository;
    private final DemandeApprovisionnementMapper mapper;
    private final CurrentUserService currentUserService;
    private final PatientNotificationWriter patientNotificationWriter;
    private final NotificationPharmacieService notificationPharmacieService;

    @Override
    @Transactional
    public DemandeApprovisionnementResponse creerDemande(CreerDemandeApprovisionnementRequest request) {
        Patient patient = currentUserService.getAuthenticatedPatient();
        validerPayloadMedicament(request);

        Pharmacie pharmacie = pharmacieRepository.findById(request.getPharmacieId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable : " + request.getPharmacieId()));

        Medicament medicament = resoudreMedicament(request);
        String nomLibre = medicament == null ? normaliserTexteObligatoire(
                request.getNomMedicamentLibre(),
                "nomMedicamentLibre est obligatoire.") : null;
        String formePharmaceutique = medicament == null
                ? normaliserTexteOptionnel(request.getFormePharmaceutique())
                : null;
        String dose = medicament == null ? normaliserTexteOptionnel(request.getDose()) : null;
        String unite = medicament == null ? normaliserTexteOptionnel(request.getUnite()) : null;

        verifierAbsenceDemandeActive(patient, pharmacie, medicament, nomLibre, formePharmaceutique, dose, unite);

        DemandeApprovisionnement demande = new DemandeApprovisionnement();
        demande.setPatient(patient);
        demande.setPharmacie(pharmacie);
        demande.setMedicament(medicament);
        demande.setNomMedicamentLibre(nomLibre);
        demande.setFormePharmaceutique(formePharmaceutique);
        demande.setDose(dose);
        demande.setUnite(unite);
        demande.setMessage(normaliserTexteOptionnel(request.getMessage()));
        demande.setStatut(StatutDemande.EN_ATTENTE);
        demande.setExpiresAtAttente(LocalDateTime.now());

        if (request.getOrdonnanceId() != null && !request.getOrdonnanceId().isBlank()) {
            lierOrdonnanceExistante(demande, patient, request.getOrdonnanceId());
        }

        DemandeApprovisionnement savedDemande = demandeRepository.save(demande);
        notifierPharmacieNouvelleDemande(savedDemande);

        return mapper.toResponse(savedDemande);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DemandeApprovisionnementResponse> getMesDemandes() {
        Patient patient = currentUserService.getAuthenticatedPatient();
        return demandeRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId())
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public void annulerDemande(Long id) {
        Patient patient = currentUserService.getAuthenticatedPatient();

        DemandeApprovisionnement demande = demandeRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + id));

        if (!demande.getPatient().getId().equals(patient.getId())) {
            throw new UnauthorizedException("Acc\u00e8s refus\u00e9 \u00e0 la demande : " + id);
        }

        if (demande.getStatut() != StatutDemande.EN_ATTENTE) {
            throw new BadRequestException(
                    "Seule une demande EN_ATTENTE peut \u00eatre annul\u00e9e. Statut actuel : "
                            + demande.getStatut());
        }

        demande.setStatut(StatutDemande.ANNULEE);
        demandeRepository.save(demande);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DemandeApprovisionnementResponse> getDemandesPharmacien() {
        Utilisateur staff = currentUserService.getAuthenticatedUser();
        verifierPermissionAssistant(staff);
        Pharmacie pharmacie = resoudrePharmacieStaff(staff);

        return demandeRepository.findByPharmacieIdOrderByCreatedAtDesc(pharmacie.getId())
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public DemandeApprovisionnementResponse traiterDemande(
            Long id,
            TraiterDemandeApprovisionnementRequest request
    ) {
        DemandeApprovisionnement demande = chargerDemandeAccessibleAuStaff(id);
        StatutDemande cible = resoudreStatutCible(request.getNextStatut());

        verifierTransitionAutorisee(demande.getStatut(), cible);

        if (cible == StatutDemande.ACCEPTEE) {
            demande.setDelaiEstime(normaliserTexteObligatoire(
                    request.getDelaiEstime(),
                    "délai Estimé est obligatoire lors de l'acceptation d'une demande."));
        }

        if (cible == StatutDemande.REFUSEE) {
            demande.setDelaiEstime(null);
        }

        if (request.getNotePharmacien() != null) {
            demande.setNotePharmacien(normaliserTexteOptionnel(request.getNotePharmacien()));
        }

        if (cible == StatutDemande.DISPONIBLE) {
            demande.setExpiresAtDisponible(LocalDateTime.now());
        }

        demande.setStatut(cible);
        DemandeApprovisionnement saved = demandeRepository.save(demande);
        notifierPatient(saved);
        return mapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void supprimerDemande(Long id) {
        DemandeApprovisionnement demande = chargerDemandeAccessibleAuStaff(id);
        demandeRepository.delete(demande);
    }

    @Override
    @Transactional(readOnly = true)
    public ApprovisionnementOrdonnanceContent getOrdonnanceImage(Long id) {
        DemandeApprovisionnement demande = chargerDemandeAccessibleAuStaff(id);

        if (demande.getOrdonnance() == null || demande.getOrdonnance().getImageUrl() == null) {
            throw new ResourceNotFoundException("Aucune ordonnance n'est disponible pour cette demande.");
        }

        Path ordonnancePath = resolveOrdonnancePath(demande.getOrdonnance().getImageUrl());

        if (Files.notExists(ordonnancePath) || !Files.isRegularFile(ordonnancePath)) {
            throw new ResourceNotFoundException("Le fichier d'ordonnance est introuvable.");
        }

        return new ApprovisionnementOrdonnanceContent(
                buildOrdonnanceResource(ordonnancePath),
                detectOrdonnanceMediaType(ordonnancePath),
                buildOrdonnanceFileName(demande.getId(), ordonnancePath)
        );
    }

    @Override
    @Transactional
    public int synchroniserDemandesDisponiblesDepuisStock(Long pharmacieId, Medicament medicament) {
        if (pharmacieId == null || medicament == null || medicament.getId() == null) {
            return 0;
        }

        List<DemandeApprovisionnement> demandesAcceptees =
                demandeRepository.findByPharmacieIdAndStatutOrderByCreatedAtAsc(
                        pharmacieId,
                        StatutDemande.ACCEPTEE);

        int updatedCount = 0;

        for (DemandeApprovisionnement demande : demandesAcceptees) {
            if (!correspondAuMedicament(demande, medicament)) {
                continue;
            }

            demande.setStatut(StatutDemande.DISPONIBLE);
            demande.setExpiresAtDisponible(LocalDateTime.now());
            DemandeApprovisionnement saved = demandeRepository.save(demande);
            notifierPatient(saved);
            updatedCount++;
        }

        return updatedCount;
    }

    private DemandeApprovisionnement chargerDemandeAccessibleAuStaff(Long id) {
        Utilisateur staff = currentUserService.getAuthenticatedUser();
        verifierPermissionAssistant(staff);
        Pharmacie pharmacie = resoudrePharmacieStaff(staff);

        DemandeApprovisionnement demande = demandeRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + id));

        if (!demande.getPharmacie().getId().equals(pharmacie.getId())) {
            throw new UnauthorizedException("Acc\u00e8s refus\u00e9 \u00e0 la demande : " + id);
        }

        return demande;
    }

    private void notifierPharmacieNouvelleDemande(DemandeApprovisionnement demande) {
        Pharmacie pharmacie = demande.getPharmacie();

        if (pharmacie == null) {
            return;
        }

        String patientNom = demande.getPatient() != null
                ? (safeText(demande.getPatient().getPrenom()) + " " + safeText(demande.getPatient().getNom())).trim()
                : "Patient inconnu";

        String nomMedicament = mapper.toResponse(demande).getNomMedicament();
        String message = "Le patient " + patientNom + " a soumis une demande pour " + nomMedicament + ".";

        notificationPharmacieService.creerNotification(
                pharmacie,
                TypeNotificationPharmacie.APPROVISIONNEMENT_EN_ATTENTE,
                "Nouvelle demande d'approvisionnement",
                message,
                buildApprovisionnementNotificationDetails(demande),
                demande.getId()
        );
    }

    private String buildApprovisionnementNotificationDetails(DemandeApprovisionnement demande) {
        String patientNom = demande.getPatient() != null
                ? (safeText(demande.getPatient().getPrenom()) + " " + safeText(demande.getPatient().getNom())).trim()
                : "-";

        String nomMedicament = mapper.toResponse(demande).getNomMedicament();
        String forme = safeText(demande.getFormePharmaceutique());
        String dose = safeText(demande.getDose());
        String unite = safeText(demande.getUnite());
        String messagePatient = safeText(demande.getMessage());
        String ordonnance = demande.getOrdonnance() != null ? "Oui" : "Non";

        return "Patient:" + patientNom
                + "|M\u00e9dicament:" + nomMedicament
                + "|Forme:" + forme
                + "|Dose:" + dose
                + "|Unite:" + unite
                + "|Ordonnance:" + ordonnance
                + "|Message:" + messagePatient;
    }

    private String safeText(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    private void notifierPatient(DemandeApprovisionnement demande) {
        if (demande.getPatient() == null) {
            return;
        }

        String titre = switch (demande.getStatut()) {
            case ACCEPTEE -> "Demande accept\u00e9e";
            case REFUSEE -> "Demande refus\u00e9e";
            case DISPONIBLE -> "M\u00e9dicament disponible";
            default -> null;
        };

        if (titre == null) {
            return;
        }

        patientNotificationWriter.createApprovisionnementNotification(
                demande.getPatient(),
                demande.getId(),
                titre,
                construireMessageNotification(demande)
        );
    }

    private String construireMessageNotification(DemandeApprovisionnement demande) {
        String nomPharmacie = demande.getPharmacie() != null ? demande.getPharmacie().getNom() : "la pharmacie";
        String nomMedicament = mapper.toResponse(demande).getNomMedicament();

        return switch (demande.getStatut()) {
            case ACCEPTEE -> {
                String message = "La" + nomPharmacie + " a accept\u00e9 votre demande pour " + nomMedicament + ".";
                if (demande.getDelaiEstime() != null && !demande.getDelaiEstime().isBlank()) {
                    message += " D\u00e9lai estim\u00e9 : " + demande.getDelaiEstime() + ".";
                }
                if (demande.getNotePharmacien() != null && !demande.getNotePharmacien().isBlank()) {
                    message += " Note : " + demande.getNotePharmacien();
                }
                yield message;
            }
            case REFUSEE -> {
                String message = "La" + nomPharmacie + " a refus\u00e9 votre demande pour " + nomMedicament + ".";
                if (demande.getNotePharmacien() != null && !demande.getNotePharmacien().isBlank()) {
                    message += " Motif : " + demande.getNotePharmacien();
                }
                yield message;
            }
            case DISPONIBLE -> "Le m\u00e9dicament " + nomMedicament + " est d\u00e9sormais disponible chez " + nomPharmacie + ".";
            default -> "";
        };
    }

    private void validerPayloadMedicament(CreerDemandeApprovisionnementRequest request) {
        boolean aMedicamentId = request.getMedicamentId() != null;
        boolean aNomLibre = request.getNomMedicamentLibre() != null
                && !request.getNomMedicamentLibre().isBlank();

        if (aMedicamentId && aNomLibre) {
            throw new BadRequestException(
                    "medicamentId et nomMedicamentLibre sont mutuellement exclusifs.");
        }
        if (!aMedicamentId && !aNomLibre) {
            throw new BadRequestException(
                    "medicamentId ou nomMedicamentLibre est obligatoire.");
        }
    }

    private Medicament resoudreMedicament(CreerDemandeApprovisionnementRequest request) {
        if (request.getMedicamentId() == null) {
            return null;
        }
        return medicamentRepository.findById(request.getMedicamentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "M\u00e9dicament introuvable : " + request.getMedicamentId()));
    }

    private void verifierAbsenceDemandeActive(
            Patient patient,
            Pharmacie pharmacie,
            Medicament medicament,
            String nomLibre,
            String formePharmaceutique,
            String dose,
            String unite
    ) {
        boolean dejaActive;

        if (medicament != null) {
            dejaActive = demandeRepository.findActiveByPatientPharmacieEtMedicament(
                    patient.getId(),
                    pharmacie.getId(),
                    medicament.getId(),
                    STATUTS_ACTIFS).isPresent();
        } else {
            dejaActive = demandeRepository.findActiveByPatientPharmacieEtNomLibre(
                    patient.getId(),
                    pharmacie.getId(),
                    nomLibre,
                    formePharmaceutique,
                    dose,
                    unite,
                    STATUTS_ACTIFS).isPresent();
        }

        if (dejaActive) {
            throw new BadRequestException(
                    "Vous avez d\u00e9j\u00e0 une demande active pour ce m\u00e9dicament dans cette pharmacie.");
        }
    }

    private void verifierPermissionAssistant(Utilisateur utilisateur) {
        if (utilisateur instanceof Assistant assistant
                && !assistant.getPermissions().contains(PermissionAssistant.APPROVISIONNEMENTS)) {
            throw new UnauthorizedException(
                    "Permission APPROVISIONNEMENTS requise pour acc\u00e9der aux demandes.");
        }
    }

    private Pharmacie resoudrePharmacieStaff(Utilisateur utilisateur) {
        if (utilisateur instanceof EmployePharmacie employe) {
            Pharmacie pharmacie = employe.getPharmacie();
            if (pharmacie == null) {
                throw new BadRequestException("Aucune pharmacie rattach\u00e9e au compte connect\u00e9.");
            }
            return pharmacie;
        }
        throw new UnauthorizedException("Acc\u00e8s r\u00e9serv\u00e9 au personnel de pharmacie.");
    }

    private StatutDemande resoudreStatutCible(String nextStatut) {
        if (nextStatut == null || nextStatut.isBlank()) {
            throw new BadRequestException("nextStatut est obligatoire.");
        }
        return switch (nextStatut.trim().toLowerCase()) {
            case "acceptee" -> StatutDemande.ACCEPTEE;
            case "disponible" -> StatutDemande.DISPONIBLE;
            case "refusee" -> StatutDemande.REFUSEE;
            default -> throw new BadRequestException(
                    "Statut non reconnu : '" + nextStatut
                            + "'. Valeurs attendues : acceptee, disponible, refusee.");
        };
    }

    private void verifierTransitionAutorisee(StatutDemande courant, StatutDemande cible) {
        boolean autorisee = switch (courant) {
            case EN_ATTENTE -> cible == StatutDemande.ACCEPTEE || cible == StatutDemande.REFUSEE;
            case ACCEPTEE -> cible == StatutDemande.DISPONIBLE;
            default -> false;
        };

        if (!autorisee) {
            throw new BadRequestException(
                    "Transition interdite : " + courant + " -> " + cible + '.');
        }
    }

    private boolean correspondAuMedicament(DemandeApprovisionnement demande, Medicament medicament) {
        if (demande.getMedicament() != null) {
            return demande.getMedicament().getId().equals(medicament.getId());
        }

        return texteEquivalent(demande.getNomMedicamentLibre(), medicament.getNomCommercial())
                && champOptionnelEquivalent(demande.getFormePharmaceutique(), toFormeLabel(medicament.getForme()))
                && champOptionnelEquivalent(demande.getDose(), medicament.getDosage())
                && champOptionnelEquivalent(demande.getUnite(), medicament.getUniteDosage());
    }

    private boolean champOptionnelEquivalent(String demandeValue, String stockValue) {
        if (demandeValue == null || demandeValue.isBlank()) {
            return true;
        }
        return texteEquivalent(demandeValue, stockValue);
    }

    private boolean texteEquivalent(String left, String right) {
        return normaliserPourComparaison(left).equals(normaliserPourComparaison(right));
    }

    private String normaliserPourComparaison(String value) {
        if (value == null) {
            return "";
        }

        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .trim()
                .toLowerCase()
                .replaceAll("\\p{M}+", "");
    }

    private String toFormeLabel(FormeMedicament forme) {
        if (forme == null) {
            return null;
        }

        return switch (forme) {
            case COMPRIME -> "Comprime";
            case GELULE -> "Gelule";
            case SIROP -> "Sirop";
            case INJECTABLE -> "Injectable";
            case POMMADE -> "Pommade";
            case SUPPOSITOIRE -> "Suppositoire";
            case POUDRE -> "Poudre";
        };
    }

    private void lierOrdonnanceExistante(DemandeApprovisionnement demande, Patient patient, String ordonnanceId) {
        Long parsedOrdonnanceId = parseIdentifiant(ordonnanceId, "ordonnanceId");

        Ordonnance ordonnance = ordonnanceRepository
                .findByIdAndPatientIdWithDetails(parsedOrdonnanceId, patient.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ordonnance introuvable avec l'identifiant : " + ordonnanceId));

        demande.setOrdonnance(ordonnance);
    }

    private Long parseIdentifiant(String valeur, String nomChamp) {
        if (valeur == null || valeur.isBlank()) {
            throw new BadRequestException(nomChamp + " est obligatoire.");
        }
        try {
            return Long.valueOf(valeur.trim());
        } catch (NumberFormatException exception) {
            throw new BadRequestException(nomChamp + " doit \u00eatre un identifiant num\u00e9rique valide.");
        }
    }

    private String normaliserTexteObligatoire(String value, String messageErreur) {
        String normalized = normaliserTexteOptionnel(value);
        if (normalized == null) {
            throw new BadRequestException(messageErreur);
        }
        return normalized;
    }

    private String normaliserTexteOptionnel(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Path resolveOrdonnancePath(String storedImageUrl) {
        if (storedImageUrl == null || storedImageUrl.isBlank()) {
            throw new ResourceNotFoundException("Aucune ordonnance n'est disponible pour cette demande.");
        }

        String normalized = storedImageUrl.trim().replace("\\", "/");

        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            throw new BadRequestException("Les ordonnances distantes ne sont pas support\u00e9es par cet endpoint.");
        }

        if (normalized.startsWith("/uploads/")) {
            normalized = normalized.substring("/uploads/".length());
        } else if (normalized.startsWith("uploads/")) {
            normalized = normalized.substring("uploads/".length());
        } else if (normalized.startsWith("storage/")) {
            normalized = normalized.substring("storage/".length());
        }

        Path uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path ordonnancesRoot = uploadRoot.resolve("ordonnances").normalize();
        Path ordonnancePath = uploadRoot.resolve(normalized).normalize();

        if (!ordonnancePath.startsWith(ordonnancesRoot)) {
            throw new BadRequestException("Chemin d'ordonnance invalide.");
        }

        return ordonnancePath;
    }

    private Resource buildOrdonnanceResource(Path ordonnancePath) {
        try {
            Resource resource = new UrlResource(ordonnancePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Le fichier d'ordonnance est introuvable.");
            }

            return resource;
        } catch (MalformedURLException exception) {
            throw new BadRequestException("Chemin d'ordonnance invalide.");
        }
    }

    private MediaType detectOrdonnanceMediaType(Path ordonnancePath) {
        try {
            String contentType = Files.probeContentType(ordonnancePath);
            if (contentType != null && !contentType.isBlank()) {
                return MediaType.parseMediaType(contentType);
            }
        } catch (IOException ignored) {
        }

        String fileName = ordonnancePath.getFileName().toString().toLowerCase();

        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (fileName.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        if (fileName.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }
        return MediaType.IMAGE_JPEG;
    }

    private String buildOrdonnanceFileName(Long demandeId, Path ordonnancePath) {
        String fileName = ordonnancePath.getFileName().toString();
        int extensionIndex = fileName.lastIndexOf('.');
        String extension = extensionIndex >= 0 ? fileName.substring(extensionIndex).toLowerCase() : ".jpg";
        return "approvisionnement-" + demandeId + "-ordonnance" + extension;
    }
}
