package pharmalink.app.shared.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void sendPharmacyActivationEmail(
            String toEmail,
            String ownerFullName,
            String pharmacyName,
            String activationLink
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Activation de votre compte pharmacien");

            helper.setText(buildActivationEmail(ownerFullName, pharmacyName, activationLink), true);

            mailSender.send(message);

        } catch (MessagingException e) {
            throw new RuntimeException("Erreur lors de l'envoi de l'email d'activation", e);
        }
    }

    private String buildActivationEmail(String ownerFullName, String pharmacyName, String activationLink) {
        return """
                <html>
                  <body style="font-family: Arial, sans-serif; color: #1f2937;">
                    <h2>Activation de votre compte pharmacien</h2>
                    <p>Bonjour %s,</p>
                    <p>Votre demande pour la pharmacie <strong>%s</strong> a été validée.</p>
                    <p>Pour activer votre compte et définir votre mot de passe, cliquez sur le lien ci-dessous :</p>
                    <p>
                      <a href="%s" style="display:inline-block;padding:12px 18px;background:#0ea5a4;color:white;text-decoration:none;border-radius:8px;">
                        Activer mon compte
                      </a>
                    </p>
                    <p>Ce lien est valable pendant <strong>48 heures</strong>.</p>
                  </body>
                </html>
                """.formatted(ownerFullName, pharmacyName, activationLink);
    }
}
