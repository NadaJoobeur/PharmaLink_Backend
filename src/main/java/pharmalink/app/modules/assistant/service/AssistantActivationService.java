package pharmalink.app.modules.assistant.service;

import pharmalink.app.modules.assistant.dto.AssistantSetPasswordRequest;
import pharmalink.app.modules.auth.dto.ActivationResponse;

public interface AssistantActivationService {

    ActivationResponse activateAssistant(AssistantSetPasswordRequest request);
}
