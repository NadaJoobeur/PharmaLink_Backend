package pharmalink.app.modules.admin.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.modules.pharmacie.dto.PharmacieResponse;
import pharmalink.app.modules.pharmacie.mapper.PharmacieMapper;
import pharmalink.app.modules.pharmacie.model.Pharmacie;
import pharmalink.app.modules.pharmacie.model.StatutPharmacie;
import pharmalink.app.modules.pharmacie.repo.PharmacieRepository;
import pharmalink.app.shared.exception.ResourceNotFoundException;
import pharmalink.app.shared.service.EmailService;
import pharmalink.app.shared.util.JwtUtil;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

// Ce fichier gère les actions admin sur les pharmacies.
// Il centralise la consultation, l'approbation, le refus et l'envoi du lien d'activation.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminPharmacieServiceImpl implements AdminPharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    @Value("${app.frontend.activation-url}")
    private String frontendActivationUrl;

    // Cette méthode retourne toutes les pharmacies triées par date décroissante.
    // Elle alimente la liste admin et ses filtres par statut.
    @Override
    public List<PharmacieResponse> getAllPharmacies() {
        return pharmacieRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Pharmacie::getDateCreation).reversed())
                .map(pharmacieMapper::toResponse)
                .toList();
    }

    // Cette méthode retourne une pharmacie précise.
    // Elle est utilisée pour afficher le détail dans le modal admin.
    @Override
    public PharmacieResponse getPharmacyById(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        return pharmacieMapper.toResponse(pharmacie);
    }

    // Cette méthode retourne un document justificatif de la pharmacie.
    // Elle sécurise le chemin avant de servir le fichier.
    @Override
    public PharmacieDocumentContent getPharmacyDocument(Long id, String type) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        String relativePath = resolveDocumentPath(pharmacie, type);
        Path storageRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path documentPath = storageRoot.resolve(relativePath).normalize();

        if (!documentPath.startsWith(storageRoot) || Files.notExists(documentPath) || !Files.isRegularFile(documentPath)) {
            throw new ResourceNotFoundException("Document introuvable pour la pharmacie avec l'id : " + id);
        }

        MediaType mediaType = detectMediaType(documentPath);
        Resource resource = new PathResource(documentPath);

        return new PharmacieDocumentContent(resource, mediaType, documentPath.getFileName().toString());
    }

    // Cette méthode approuve une pharmacie en attente et envoie le lien d'activation.
    // Elle enregistre aussi la date d'envoi pour pouvoir calculer l'expiration de l'invitation.
    @Override
    @Transactional
    public PharmacieResponse validatePharmacy(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        if (pharmacie.getStatut() != StatutPharmacie.EN_ATTENTE) {
            throw new RuntimeException("Seules les demandes en attente peuvent être approuvées");
        }

        pharmacie.setStatut(StatutPharmacie.APPROUVEE);
        pharmacie.setDateEnvoiLienActivation(LocalDateTime.now());
        pharmacie.setMotifRefus(null);

        String activationToken = jwtUtil.generatePharmacyActivationToken(
                pharmacie.getId(),
                pharmacie.getOwnerEmail()
        );

        String activationLink = buildActivationLink(activationToken);

        emailService.sendPharmacyActivationEmail(
                pharmacie.getOwnerEmail(),
                pharmacie.getOwnerPrenom() + " " + pharmacie.getOwnerNom(),
                pharmacie.getNom(),
                activationLink
        );

        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);
        return pharmacieMapper.toResponse(savedPharmacie);
    }

    // Cette méthode refuse une pharmacie en attente.
    // Elle conserve le motif pour l'afficher ensuite dans l'interface admin.
    @Override
    @Transactional
    public PharmacieResponse rejectPharmacy(Long id, String motif) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        if (pharmacie.getStatut() != StatutPharmacie.EN_ATTENTE) {
            throw new RuntimeException("Seules les demandes en attente peuvent être refusées");
        }

        pharmacie.setStatut(StatutPharmacie.REFUSEE);
        pharmacie.setMotifRefus(motif);

        emailService.sendPharmacyRejectionEmail(
                pharmacie.getOwnerEmail(),
                pharmacie.getOwnerPrenom() + " " + pharmacie.getOwnerNom(),
                pharmacie.getNom(),
                motif
        );

        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);
        return pharmacieMapper.toResponse(savedPharmacie);
    }

    // Cette méthode construit le lien frontend contenant le token signé.
    // Elle prépare l'URL qui sera envoyée par email au pharmacien.
    private String buildActivationLink(String token) {
        return frontendActivationUrl + "?token=" +
                URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    // Cette méthode choisit le bon chemin de document selon le type demandé.
    // Elle évite de dupliquer la logique de sélection des pièces jointes.
    private String resolveDocumentPath(Pharmacie pharmacie, String type) {
        return switch (type.toLowerCase()) {
            case "cnopt" -> pharmacie.getCheminCnopt();
            case "autorisation" -> pharmacie.getCheminAutorisation();
            default -> throw new ResourceNotFoundException("Type de document invalide : " + type);
        };
    }

    // Cette méthode détecte le type MIME du document.
    // Elle permet de servir correctement les pdf et les images côté navigateur.
    private MediaType detectMediaType(Path documentPath) {
        try {
            String contentType = Files.probeContentType(documentPath);
            if (contentType != null && !contentType.isBlank()) {
                return MediaType.parseMediaType(contentType);
            }
        } catch (Exception ignored) {
        }

        String fileName = documentPath.getFileName().toString().toLowerCase();

        if (fileName.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        }
        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }

        return MediaType.APPLICATION_OCTET_STREAM;
    }
}
