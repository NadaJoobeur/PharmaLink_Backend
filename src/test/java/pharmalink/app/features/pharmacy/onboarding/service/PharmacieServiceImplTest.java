package pharmalink.app.features.pharmacy.onboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.mapper.PharmacieMapper;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieRegisterRequest;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieResponse;

@ExtendWith(MockitoExtension.class)
class PharmacieServiceImplTest {

    @Mock
    private PharmacieRepository pharmacieRepository;

    @Mock
    private PharmacieMapper pharmacieMapper;

    @Mock
    private PharmacieDocumentStorageService pharmacieDocumentStorageService;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private PharmacieServiceImpl pharmacieService;

    @Test
    void registerRejectsWhenOwnerEmailAlreadyBelongsToExistingUser() {
        PharmacieRegisterRequest request = buildRequest("  OWNER@Test.Local ");

        when(pharmacieRepository.existsByOwnerEmailIgnoreCase("owner@test.local")).thenReturn(false);
        when(utilisateurRepository.existsByEmailIgnoreCase("owner@test.local")).thenReturn(true);

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> pharmacieService.register(request)
        );

        assertThat(exception.getMessage()).isEqualTo("Un utilisateur existe deja avec cet email proprietaire");
        verify(pharmacieRepository, never()).save(any(Pharmacie.class));
        verify(pharmacieDocumentStorageService, never()).store(any(), any(), any());
    }

    @Test
    void registerNormalizesOwnerEmailBeforeSavingPharmacy() {
        PharmacieRegisterRequest request = buildRequest("  OWNER@Test.Local ");
        PharmacieResponse response = PharmacieResponse.builder().id(42L).ownerEmail("owner@test.local").build();

        when(pharmacieRepository.existsByOwnerEmailIgnoreCase("owner@test.local")).thenReturn(false);
        when(utilisateurRepository.existsByEmailIgnoreCase("owner@test.local")).thenReturn(false);
        when(pharmacieRepository.save(any(Pharmacie.class)))
                .thenAnswer(invocation -> {
                    Pharmacie pharmacie = invocation.getArgument(0);
                    if (pharmacie.getId() == null) {
                        pharmacie.setId(42L);
                    }
                    return pharmacie;
                });
        when(pharmacieDocumentStorageService.store(42L, request.getCnopt(), "cnopt")).thenReturn("docs/42/cnopt.pdf");
        when(pharmacieDocumentStorageService.store(42L, request.getAutorisation(), "autorisation"))
                .thenReturn("docs/42/autorisation.pdf");
        when(pharmacieMapper.toResponse(any(Pharmacie.class))).thenReturn(response);

        pharmacieService.register(request);

        ArgumentCaptor<Pharmacie> captor = ArgumentCaptor.forClass(Pharmacie.class);
        verify(pharmacieRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(Pharmacie::getOwnerEmail)
                .contains("owner@test.local");
    }

    private PharmacieRegisterRequest buildRequest(String ownerEmail) {
        PharmacieRegisterRequest request = new PharmacieRegisterRequest();
        request.setNom("Pharmacie Test");
        request.setTelephone("11111111");
        request.setHoraires("24/7");
        request.setNumeroBatiment("10");
        request.setRue("Rue Test");
        request.setVille("Tunis");
        request.setCodePostal(1000);
        request.setPays("Tunisie");
        request.setLatitude(36.8);
        request.setLongitude(10.1);
        request.setOwnerNom("Owner");
        request.setOwnerPrenom("Test");
        request.setOwnerEmail(ownerEmail);
        request.setOwnerTelephone("22222222");
        request.setCnopt(mock(MultipartFile.class));
        request.setAutorisation(mock(MultipartFile.class));
        return request;
    }
}
