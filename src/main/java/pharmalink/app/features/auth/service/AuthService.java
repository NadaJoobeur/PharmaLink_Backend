package pharmalink.app.features.auth.service;

import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.CurrentUserResponse;
import pharmalink.app.features.auth.dto.ForgotPasswordRequest;
import pharmalink.app.features.auth.dto.LoginRequest;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.auth.dto.PatientRegisterRequest;
import pharmalink.app.features.auth.dto.ResetPasswordRequest;

// Definit le contrat des operations d'authentification et de gestion du compte.
public interface AuthService {

    // Authentifie un utilisateur et retourne la reponse de login adaptee.
    AuthResponse login(LoginRequest request);

    // Retourne les informations du compte actuellement connecte.
    CurrentUserResponse getCurrentUser(String email);

    // Retourne une reponse simple de deconnexion.
    MessageResponse logout();

    // Cree un compte patient apres validation des informations de base.
    MessageResponse registerPatient(PatientRegisterRequest request);

    // Active un compte utilisateur a partir du token de verification.
    MessageResponse verifyEmail(String token);

    // Declenche l'envoi d'un lien de reinitialisation si le compte existe.
    MessageResponse forgotPassword(ForgotPasswordRequest request);

    // Met a jour le mot de passe a partir d'un token de reset valide.
    MessageResponse resetPassword(ResetPasswordRequest request);
}
