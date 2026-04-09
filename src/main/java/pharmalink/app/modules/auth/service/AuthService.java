package pharmalink.app.modules.auth.service;

import pharmalink.app.modules.auth.dto.ForgotPasswordRequest;
import pharmalink.app.modules.auth.dto.LoginRequest;
import pharmalink.app.modules.auth.dto.AuthResponse;
import pharmalink.app.modules.auth.dto.MessageResponse;
import pharmalink.app.modules.auth.dto.PatientRegisterRequest;
import pharmalink.app.modules.auth.dto.ResetPasswordRequest;

public interface AuthService {

    /**
     * Authenticates a user and returns a JWT token.
     */
    AuthResponse login(LoginRequest request);

    /**
     * Registers a new patient account and sends an email verification link.
     */
    MessageResponse registerPatient(PatientRegisterRequest request);

    /**
     * Activates a user account from an email verification token.
     */
    MessageResponse verifyEmail(String token);

    /**
     * Sends a reset password link to the email when the account exists.
     */
    MessageResponse forgotPassword(ForgotPasswordRequest request);

    /**
     * Resets the account password from a reset token.
     */
    MessageResponse resetPassword(ResetPasswordRequest request);

}
