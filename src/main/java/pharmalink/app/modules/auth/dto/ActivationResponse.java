package pharmalink.app.modules.auth.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ActivationResponse {

    private String message;
    private String email;
}
