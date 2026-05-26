package pharmalink.app.domain.comptes.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.comptes.model.AssistantInvitationRevocation;

@Repository
// Conserve les revocations d invitations assistant afin d invalider les anciens liens.
public interface AssistantInvitationRevocationRepository extends JpaRepository<AssistantInvitationRevocation, Long> {

    Optional<AssistantInvitationRevocation> findByEmailAndPharmacieId(String email, Long pharmacieId);

    void deleteByEmailAndPharmacieId(String email, Long pharmacieId);
}
