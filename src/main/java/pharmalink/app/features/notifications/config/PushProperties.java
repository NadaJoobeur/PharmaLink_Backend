package pharmalink.app.features.notifications.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

// Holds Web Push and VAPID configuration.
@Component
@ConfigurationProperties(prefix = "app.push")
@Getter
@Setter
public class PushProperties {

    private boolean enabled = false;
    private String vapidPublicKey;
    private String vapidPrivateKey;
    private String vapidSubject = "mailto:no-reply@pharmalink.local";

    // Returns whether VAPID keys are present and push can be initialized.
    public boolean isConfigured() {
        return enabled
                && vapidPublicKey != null
                && !vapidPublicKey.isBlank()
                && vapidPrivateKey != null
                && !vapidPrivateKey.isBlank()
                && vapidSubject != null
                && !vapidSubject.isBlank();
    }
}
