package pharmalink.app.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import pharmalink.app.features.adminUsers.controller.AdminUsersController;
import pharmalink.app.features.adminUsers.service.AdminUsersService;
import pharmalink.app.features.auth.controller.AdminAuthenticationController;
import pharmalink.app.features.auth.controller.AuthController;
import pharmalink.app.features.auth.service.AdminAuthenticationService;
import pharmalink.app.features.auth.service.AuthService;
import pharmalink.app.features.medicaments.controller.AdminMedicamentController;
import pharmalink.app.features.medicaments.controller.MedicationController;
import pharmalink.app.features.medicaments.service.AdminMedicamentService;
import pharmalink.app.features.medicaments.service.RechercheMedicamentService;
import pharmalink.app.features.myProfile.controller.MyProfileController;
import pharmalink.app.features.myProfile.service.MyProfileService;
import pharmalink.app.features.notifications.controller.NotificationController;
import pharmalink.app.features.notifications.service.NotificationService;
import pharmalink.app.features.ordonnances.controller.PatientOrdonnanceController;
import pharmalink.app.features.ordonnances.service.OrdonnanceService;
import pharmalink.app.features.patientProfile.controller.PatientProfileController;
import pharmalink.app.features.patientProfile.service.PatientProfileService;
import pharmalink.app.features.pharmacy.assistants.controller.AssistantActivationController;
import pharmalink.app.features.pharmacy.assistants.controller.AssistantController;
import pharmalink.app.features.pharmacy.assistants.service.AssistantActivationService;
import pharmalink.app.features.pharmacy.assistants.service.AssistantService;
import pharmalink.app.features.pharmacy.onboarding.controller.AdminPharmacieController;
import pharmalink.app.features.pharmacy.onboarding.controller.PharmacieController;
import pharmalink.app.features.pharmacy.onboarding.controller.PharmacienOnboardingController;
import pharmalink.app.features.pharmacy.onboarding.service.AdminPharmacieService;
import pharmalink.app.features.pharmacy.onboarding.service.PharmacieService;
import pharmalink.app.features.pharmacy.onboarding.service.PharmacienActivationService;
import pharmalink.app.features.pharmacyProfile.controller.PharmacyProfileController;
import pharmalink.app.features.pharmacyProfile.service.PharmacyProfileService;
import pharmalink.app.features.recherchepharmacies.controller.PatientRecherchePharmaciesController;
import pharmalink.app.features.recherchepharmacies.service.RecherchePharmaciesService;
import pharmalink.app.features.reclamations.controller.ReclamationController;
import pharmalink.app.features.reclamations.service.ReclamationService;
import pharmalink.app.features.reservations.controller.ReservationController;
import pharmalink.app.features.reservations.service.ReservationService;
import pharmalink.app.features.stock.controller.StockController;
import pharmalink.app.features.stock.service.StockService;
import pharmalink.app.features.systemRules.controller.PatientSystemRulesController;
import pharmalink.app.features.systemRules.controller.SystemRulesController;
import pharmalink.app.features.systemRules.service.SystemRulesService;
import pharmalink.app.shared.jwt.JwtUtil;

@WebMvcTest(controllers = {
        AdminUsersController.class,
        AdminAuthenticationController.class,
        AuthController.class,
        AdminMedicamentController.class,
        MedicationController.class,
        MyProfileController.class,
        NotificationController.class,
        PatientOrdonnanceController.class,
        PatientProfileController.class,
        AssistantActivationController.class,
        AssistantController.class,
        AdminPharmacieController.class,
        PharmacieController.class,
        PharmacienOnboardingController.class,
        PharmacyProfileController.class,
        PatientRecherchePharmaciesController.class,
        ReclamationController.class,
        ReservationController.class,
        StockController.class,
        SystemRulesController.class,
        PatientSystemRulesController.class
})
@AutoConfigureMockMvc(addFilters = true)
@Import({ SecurityConfig.class, JwtFilter.class })
// Audite les acces HTTP sans token pour verifier les routes protegees et publiques.
class SecurityAccessAuditTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserDetailsServiceImpl userDetailsService;

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private PharmacyFeatureAuthorizationService pharmacyFeatureAuthorizationService;

    @MockBean
    private AdminUsersService adminUsersService;

    @MockBean
    private AdminAuthenticationService adminAuthenticationService;

    @MockBean
    private AuthService authService;

    @MockBean
    private PharmacienActivationService pharmacienActivationService;

    @MockBean
    private AdminMedicamentService adminMedicamentService;

    @MockBean
    private RechercheMedicamentService rechercheMedicamentService;

    @MockBean
    private MyProfileService myProfileService;

    @MockBean
    private NotificationService notificationService;

    @MockBean
    private OrdonnanceService ordonnanceService;

    @MockBean
    private PatientProfileService patientProfileService;

    @MockBean
    private AssistantActivationService assistantActivationService;

    @MockBean
    private AssistantService assistantService;

    @MockBean
    private AdminPharmacieService adminPharmacieService;

    @MockBean
    private PharmacieService pharmacieService;

    @MockBean
    private PharmacyProfileService pharmacyProfileService;

    @MockBean
    private RecherchePharmaciesService recherchePharmaciesService;

    @MockBean
    private ReclamationService reclamationService;

    @MockBean
    private ReservationService reservationService;

    @MockBean
    private StockService stockService;

    @MockBean
    private SystemRulesService systemRulesService;

    // Verifie que les routes sensibles refusent les requetes sans token.
    @Test
    void protectedRoutesRejectRequestsWithoutToken() throws Exception {
        assertRejectedWithoutToken(mockMvc.perform(get("/api/admin/users")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/admin/users/1/photo")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/admin/medicaments")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/auth/me")));
        assertRejectedWithoutToken(mockMvc.perform(post("/api/auth/logout")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/me/profile")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/medications/search")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/notifications")));
        assertRejectedWithoutToken(mockMvc.perform(post("/api/patient/ordonnances")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/patient/profile")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/patient/pharmacies/search")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/patient/system-rules")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/pharmacien/assistants")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/pharmacien/profile/pharmacy")));
        assertRejectedWithoutToken(mockMvc.perform(post("/api/pharmacien/onboarding/complete")
                .contentType(MediaType.MULTIPART_FORM_DATA)));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/reclamations")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/reservations")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/pharmacies/1/stocks")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/admin/pharmacies")));
        assertRejectedWithoutToken(mockMvc.perform(get("/api/admin/system-rules")));
        assertRejectedWithoutToken(mockMvc.perform(patch("/api/notifications/1/read")));
        assertRejectedWithoutToken(mockMvc.perform(get("/uploads/users/25/profile.jpg")));
        assertRejectedWithoutToken(mockMvc.perform(get("/uploads/staff/4/profile.jpg")));
    }

    // Verifie que les routes publiques restent atteignables sans bearer token.
    @Test
    void publicRoutesRemainReachableWithoutBearerToken() throws Exception {
        assertPubliclyReachable(mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(post("/api/auth/activate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(post("/api/auth/patient/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(get("/api/auth/verify-email").param("token", "demo")));
        assertPubliclyReachable(mockMvc.perform(get("/api/auth/verify-email-redirect").param("token", "demo")));
        assertPubliclyReachable(mockMvc.perform(post("/api/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(post("/api/auth/reset-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(post("/api/auth/assistants/activate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(post("/api/admin/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(post("/api/admin/verify-totp")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(post("/api/admin/qr-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")));
        assertPubliclyReachable(mockMvc.perform(multipart("/api/pharmacie/register")));
    }

    // Verifie qu une reponse sans token est bien refusee par la securite.
    private void assertRejectedWithoutToken(ResultActions resultActions) throws Exception {
        int status = resultActions.andReturn().getResponse().getStatus();
        assertThat(status).isIn(401, 403);
    }

    // Verifie qu une route publique ne renvoie pas une erreur d authentification.
    private void assertPubliclyReachable(ResultActions resultActions) throws Exception {
        int status = resultActions.andReturn().getResponse().getStatus();
        assertThat(status).isNotIn(401, 403);
    }
}
