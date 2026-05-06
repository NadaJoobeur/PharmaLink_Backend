package pharmalink.app.features.reclamations.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Transporte un evenement SSE dedie aux reclamations pharmacie.
public class ReclamationStreamPayload {

    private String event;
    private Long reclamationId;
    private String actorName;
    private ReclamationResponse reclamation;
    private LocalDateTime sentAt;
}
