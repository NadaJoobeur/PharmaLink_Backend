package pharmalink.app.modules.auth.service;

import pharmalink.app.modules.auth.dto.LoginRequest;
import pharmalink.app.modules.auth.dto.RegisterRequest;
import pharmalink.app.modules.auth.dto.AuthResponse;

public interface AuthService {

    // Retourne un JWT token si les credentials sont valides
    AuthResponse login(LoginRequest request);

    // Crée un nouvel utilisateur et retourne un JWT token
    AuthResponse register(RegisterRequest request);

}
