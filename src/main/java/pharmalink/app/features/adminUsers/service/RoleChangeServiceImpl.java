package pharmalink.app.features.adminUsers.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.comptes.model.PermissionAssistant;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.PharmacienRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.adminUsers.dto.AdminUserDetailResponse;
import pharmalink.app.features.adminUsers.dto.RoleChangeRequest;
import pharmalink.app.features.adminUsers.dto.RoleChangeResponse;
import pharmalink.app.features.adminUsers.mapper.AdminUsersMapper;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

// Gere la transition de role d un utilisateur via SQL natif pour contourner la limitation JPA JOINED.
@Service
@RequiredArgsConstructor
@Transactional
public class RoleChangeServiceImpl implements RoleChangeService {

    private final UtilisateurRepository utilisateurRepository;
    private final PharmacieRepository pharmacieRepository;
    private final PharmacienRepository pharmacienRepository;
    private final AdminUsersMapper adminUsersMapper;

    // EntityManager injecte separement car @PersistenceContext n est pas gere par @RequiredArgsConstructor.
    @PersistenceContext
    private EntityManager entityManager;

    // Roles qui necessitent une ligne dans la table employes_pharmacie.
    private static final Set<Role> ROLES_EMPLOYE = Set.of(Role.PHARMACIEN, Role.ASSISTANT);

    @Override
    // Point d entree principal : orchestre la validation puis la transition de role.
    public RoleChangeResponse changeRole(String currentAdminEmail, Long userId, RoleChangeRequest request) {

        Utilisateur utilisateur = utilisateurRepository.findByIdAndEmailNot(userId, currentAdminEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable avec l id : " + userId));

        Role ancienRole = utilisateur.getRole();
        Role nouveauRole = request.getNouveauRole();

        validerTransition(ancienRole, nouveauRole, request);

        Pharmacie pharmacieCible = resolverPharmacieCible(nouveauRole, request.getPharmacieId());

        supprimerAncienneTableEnfant(userId, ancienRole, nouveauRole);
        gererEmployesPharmacie(userId, ancienRole, nouveauRole, pharmacieCible);
        insererNouvelleTableEnfant(userId, nouveauRole, request);
        mettreAJourUtilisateur(userId, ancienRole, nouveauRole, request);

        // Vider le cache JPA L1 pour forcer un rechargement propre depuis la BDD.
        entityManager.clear();

        Utilisateur utilisateurMisAJour = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable apres mise a jour"));

        Pharmacien linkedPharmacien = resolverLinkedPharmacien(utilisateurMisAJour);
        AdminUserDetailResponse detail = adminUsersMapper.toDetail(utilisateurMisAJour, linkedPharmacien);

        return RoleChangeResponse.builder()
                .utilisateur(detail)
                .messageInfo(construireMessageInfo(ancienRole, nouveauRole, request))
                .build();
    }

    // Verifie les regles metier avant toute modification en base.
    private void validerTransition(Role ancienRole, Role nouveauRole, RoleChangeRequest request) {

        if (ancienRole == nouveauRole) {
            throw new BadRequestException("L utilisateur a deja le role " + nouveauRole.name() + ".");
        }

        if (Boolean.FALSE.equals(request.getDefinitif()) && request.getDateFinRoleTemporaire() == null) {
            throw new BadRequestException("La date de fin est obligatoire pour un role temporaire.");
        }

        if (estEmploye(nouveauRole) && request.getPharmacieId() == null) {
            throw new BadRequestException("L identifiant de la pharmacie est obligatoire pour le role " + nouveauRole.name() + ".");
        }
    }

    // Charge et verifie la pharmacie cible si le nouveau role l exige.
    private Pharmacie resolverPharmacieCible(Role nouveauRole, Long pharmacieId) {
        if (!estEmploye(nouveauRole)) {
            return null;
        }

        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException("Pharmacie introuvable avec l id : " + pharmacieId));

        if (pharmacie.getStatut() != StatutPharmacie.ACTIVE) {
            throw new BadRequestException("La pharmacie doit etre active pour accueillir un " + nouveauRole.name() + ".");
        }

        // Une pharmacie ne peut avoir qu un seul pharmacien actif a la fois.
        if (nouveauRole == Role.PHARMACIEN) {
            boolean pharmacieDejaOccupee = pharmacienRepository
                    .findFirstByPharmacieIdAndStatut(pharmacie.getId(), StatutUtilisateur.ACTIF)
                    .isPresent();

            if (pharmacieDejaOccupee) {
                throw new BadRequestException(
                    "La pharmacie « " + pharmacie.getNom() + " » a deja un pharmacien actif. " +
                    "Retirez-le d abord avant d en affecter un nouveau."
                );
            }
        }

        return pharmacie;
    }

    // Supprime la ligne de l ancienne table enfant specifique au role (patients, admins, pharmaciens ou assistants).
    private void supprimerAncienneTableEnfant(Long userId, Role ancienRole, Role nouveauRole) {
        switch (ancienRole) {
            case PATIENT -> {
                // Respecter l ordre des FK : notifications → ordonnances → lignes_reservation → reservations → patients.
                entityManager
                        .createNativeQuery("DELETE FROM notifications_patients WHERE patient_id = :id")
                        .setParameter("id", userId)
                        .executeUpdate();
                entityManager
                        .createNativeQuery("DELETE FROM ordonnances WHERE patient_id = :id")
                        .setParameter("id", userId)
                        .executeUpdate();
                entityManager
                        .createNativeQuery("DELETE FROM lignes_reservation WHERE reservation_id IN (SELECT id FROM reservations WHERE patient_id = :id)")
                        .setParameter("id", userId)
                        .executeUpdate();
                entityManager
                        .createNativeQuery("DELETE FROM reservations WHERE patient_id = :id")
                        .setParameter("id", userId)
                        .executeUpdate();
                entityManager
                        .createNativeQuery("DELETE FROM patients WHERE utilisateur_id = :id")
                        .setParameter("id", userId)
                        .executeUpdate();
            }

            case ADMIN -> entityManager
                    .createNativeQuery("DELETE FROM admins WHERE utilisateur_id = :id")
                    .setParameter("id", userId)
                    .executeUpdate();

            case PHARMACIEN -> {
                entityManager
                        .createNativeQuery("DELETE FROM pharmaciens WHERE utilisateur_id = :id")
                        .setParameter("id", userId)
                        .executeUpdate();
                // Supprimer la ligne employes_pharmacie seulement si le nouveau role ne l exige plus.
                if (!estEmploye(nouveauRole)) {
                    entityManager
                            .createNativeQuery("DELETE FROM employes_pharmacie WHERE utilisateur_id = :id")
                            .setParameter("id", userId)
                            .executeUpdate();
                }
            }

            case ASSISTANT -> {
                entityManager
                        .createNativeQuery("DELETE FROM assistants WHERE utilisateur_id = :id")
                        .setParameter("id", userId)
                        .executeUpdate();
                // Supprimer la ligne employes_pharmacie seulement si le nouveau role ne l exige plus.
                if (!estEmploye(nouveauRole)) {
                    entityManager
                            .createNativeQuery("DELETE FROM employes_pharmacie WHERE utilisateur_id = :id")
                            .setParameter("id", userId)
                            .executeUpdate();
                }
            }
        }
    }

    // Cree ou met a jour la ligne employes_pharmacie selon la direction de la transition.
    private void gererEmployesPharmacie(Long userId, Role ancienRole, Role nouveauRole, Pharmacie pharmacieCible) {
        boolean ancienEstEmploye = estEmploye(ancienRole);
        boolean nouveauEstEmploye = estEmploye(nouveauRole);

        if (!ancienEstEmploye && nouveauEstEmploye) {
            // Transition vers un role employe : creer la ligne employes_pharmacie.
            entityManager
                    .createNativeQuery("INSERT INTO employes_pharmacie (utilisateur_id, pharmacie_id) VALUES (:userId, :pharmacieId)")
                    .setParameter("userId", userId)
                    .setParameter("pharmacieId", pharmacieCible.getId())
                    .executeUpdate();

        } else if (ancienEstEmploye && nouveauEstEmploye) {
            // Transition entre deux roles employes : mettre a jour la pharmacie si elle change.
            entityManager
                    .createNativeQuery("UPDATE employes_pharmacie SET pharmacie_id = :pharmacieId WHERE utilisateur_id = :userId")
                    .setParameter("pharmacieId", pharmacieCible.getId())
                    .setParameter("userId", userId)
                    .executeUpdate();
        }
        // Si ancienEstEmploye && !nouveauEstEmploye : la suppression est deja faite dans supprimerAncienneTableEnfant.
    }

    // Insere la ligne dans la nouvelle table enfant du role cible.
    private void insererNouvelleTableEnfant(Long userId, Role nouveauRole, RoleChangeRequest request) {
        switch (nouveauRole) {
            case PATIENT -> entityManager
                    .createNativeQuery("INSERT INTO patients (utilisateur_id) VALUES (:id)")
                    .setParameter("id", userId)
                    .executeUpdate();

            case ADMIN -> entityManager
                    .createNativeQuery("INSERT INTO admins (utilisateur_id, totp_secret) VALUES (:id, NULL)")
                    .setParameter("id", userId)
                    .executeUpdate();

            case PHARMACIEN -> entityManager
                    .createNativeQuery("INSERT INTO pharmaciens (utilisateur_id) VALUES (:id)")
                    .setParameter("id", userId)
                    .executeUpdate();

            case ASSISTANT -> {
                String permissionsCSV = convertirPermissionsEnCSV(request.getPermissions());
                entityManager
                        .createNativeQuery(
                                "INSERT INTO assistants (utilisateur_id, permissions, statut_assistant, date_activation, date_dernier_envoi_invitation) " +
                                "VALUES (:id, :permissions, 'ACTIVE', :dateActivation, NULL)"
                        )
                        .setParameter("id", userId)
                        .setParameter("permissions", permissionsCSV)
                        .setParameter("dateActivation", LocalDateTime.now())
                        .executeUpdate();
            }
        }
    }

    // Met a jour les champs de role et de temporalite dans la table utilisateurs.
    private void mettreAJourUtilisateur(Long userId, Role ancienRole, Role nouveauRole, RoleChangeRequest request) {
        boolean definitif = Boolean.TRUE.equals(request.getDefinitif());

        // Memorise la pharmacie d origine uniquement si l ancien role est employe et le changement est temporaire.
        Long pharmacieOriginalId = (!definitif && estEmploye(ancienRole)) ? request.getPharmacieId() : null;

        entityManager
                .createNativeQuery(
                        "UPDATE utilisateurs SET " +
                        "role = :nouveauRole, " +
                        "role_originel = :roleOriginel, " +
                        "date_fin_role_temporaire = :dateFin, " +
                        "role_temporaire_actif = :actif, " +
                        "pharmacie_original_id = :pharmacieOriginalId " +
                        "WHERE id = :id"
                )
                .setParameter("nouveauRole", nouveauRole.name())
                .setParameter("roleOriginel", definitif ? null : ancienRole.name())
                .setParameter("dateFin", definitif ? null : request.getDateFinRoleTemporaire())
                .setParameter("actif", !definitif)
                .setParameter("pharmacieOriginalId", definitif ? null : pharmacieOriginalId)
                .setParameter("id", userId)
                .executeUpdate();
    }

    // Retourne le pharmacien actif lie a l utilisateur si c est un assistant ou un pharmacien.
    private Pharmacien resolverLinkedPharmacien(Utilisateur utilisateur) {
        if (utilisateur instanceof pharmalink.app.domain.comptes.model.Pharmacien pharmacien) {
            return pharmacien;
        }

        if (utilisateur instanceof pharmalink.app.domain.comptes.model.Assistant assistant
                && assistant.getPharmacie() != null) {
            return pharmacienRepository
                    .findFirstByPharmacieIdAndStatut(assistant.getPharmacie().getId(), StatutUtilisateur.ACTIF)
                    .orElse(null);
        }

        return null;
    }

    // Construit un message lisible decrivant le changement effectue.
    private String construireMessageInfo(Role ancienRole, Role nouveauRole, RoleChangeRequest request) {
        boolean definitif = Boolean.TRUE.equals(request.getDefinitif());
        String base = "Role change de " + ancienRole.name() + " vers " + nouveauRole.name();
        if (definitif) {
            return base + " (definitif).";
        }
        return base + " (temporaire, expire le " + request.getDateFinRoleTemporaire() + ").";
    }

    // Convertit un Set de permissions en chaine CSV compatible avec PermissionAssistantConverter.
    private String convertirPermissionsEnCSV(Set<PermissionAssistant> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return "";
        }
        return permissions.stream()
                .filter(Objects::nonNull)
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(","));
    }

    // Retourne vrai si le role necessite une ligne dans la table employes_pharmacie.
    private boolean estEmploye(Role role) {
        return ROLES_EMPLOYE.contains(role);
    }
}
