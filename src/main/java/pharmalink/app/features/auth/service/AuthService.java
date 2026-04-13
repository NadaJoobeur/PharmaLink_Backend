package pharmalink.app.features.auth.service;

import pharmalink.app.features.auth.dto.AuthResponse;
import pharmalink.app.features.auth.dto.ForgotPasswordRequest;
import pharmalink.app.features.auth.dto.LoginRequest;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.auth.dto.PatientRegisterRequest;
import pharmalink.app.features.auth.dto.ResetPasswordRequest;

// Definit le contrat des operations d'authentification et de gestion du compte.
public interface AuthService {

    /**
     * Authenticates a user and returns a JWT token.
     */
// Authentifie un utilisateur et retourne la reponse de login adaptee.
    AuthResponse login(LoginRequest request);

    /**
     * Registers a new patient account and sends an email verification link.
     */
// Cree un compte patient apres validation des informations de base.
    MessageResponse registerPatient(PatientRegisterRequest request);

    /**
     * Activates a user account from an email verification token.
     */
// Active un compte utilisateur a partir du token de verification.
    MessageResponse verifyEmail(String token);

    /**
     * Sends a reset password link to the email when the account exists.
     */
// Declenche l'envoi d'un lien de reinitialisation si le compte existe.
    MessageResponse forgotPassword(ForgotPasswordRequest request);

    /**
     * Resets the account password from a reset token.
     */
// Met a jour le mot de passe a partir d'un token de reset valide.
    MessageResponse resetPassword(ResetPasswordRequest request);

}
