package pharmalink.app.shared.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Async;

/**
 * Ce service centralise l'envoi des emails de l'application.
 * Il gère les emails HTML mÃ©tier et les emails simples comme le reset password.
 */
@Service
@RequiredArgsConstructor
@Slf4j
// Centralise l'envoi des emails applicatifs et la construction de leurs contenus.
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    /**
     * Cette méthode envoie l'email d'activation du compte pharmacien.
     * Le contenu est envoyé en HTML.
     */
// Envoie l'email d'activation du compte pharmacien proprietaire.
    @Async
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
            log.error("Erreur lors de l'envoi de l'email d'activation vers {}", toEmail, e);
        }
    }

    /**
     * Cette méthode envoie l'email de refus d'inscription d'une pharmacie.
     * Le contenu est envoyé en HTML avec le motif du refus.
     */
// Envoie l'email de refus d'une demande pharmacie.
    @Async
    public void sendPharmacyRejectionEmail(
            String toEmail,
            String ownerFullName,
            String pharmacyName,
            String rejectionReason
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Refus de votre demande d'inscription pharmacie");
            helper.setText(buildRejectionEmail(ownerFullName, pharmacyName, rejectionReason), true);

            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Erreur lors de l'envoi de l'email de refus vers {}", toEmail, e);
        }
    }

    /**
     * Cette mÃ©thode envoie l'email d'activation du compte assistant.
     * Le contenu est envoyé en HTML.
     */
// Envoie l'email d'activation du compte assistant.
    @Async
    public void sendAssistantActivationEmail(
            String toEmail,
            String assistantFullName,
            String pharmacyName,
            String activationLink
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Activation de votre compte assistant");
            helper.setText(buildAssistantActivationEmail(assistantFullName, pharmacyName, activationLink), true);

            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Erreur lors de l'envoi de l'email d'activation assistant vers {}", toEmail, e);
        }
    }

    /**
     * Cette mÃ©thode envoie un email de vÃ©rification de compte en texte simple.
     * Elle est prÃ©vue pour le flow de vÃ©rification email gÃ©nÃ©rique.
     */
// Envoie un email simple de verification de compte.
    @Async
    public void sendAccountVerificationEmail(String to, String from, String verificationLink) {
        String subject = "Verify your MedFinder account";
        String body = "Welcome to MedFinder. Click this link to verify your account: " + verificationLink;

        sendEmail(to, from, subject, body);
    }

    /**
     * Cette mÃ©thode envoie un email de rÃ©initialisation du mot de passe.
     * Elle utilise un email simple en texte brut.
     */
// Envoie un email simple de reinitialisation du mot de passe.
    @Async
    public void sendPasswordResetEmail(String to, String from, String resetLink) {
        String subject = "Reset your MedFinder password";
        String body = "You requested a password reset. Click this link to reset your password: " + resetLink;

        sendEmail(to, from, subject, body);
    }

    /**
     * Cette mÃ©thode envoie un email texte simple avec les paramÃ¨tres fournis.
     * Elle sert de base aux emails gÃ©nÃ©riques.
     */
// Envoie un email texte brut a partir des parametres fournis.
    @Async
    public void sendEmail(String to, String from, String subject, String body) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(to);
            message.setFrom(from);
            message.setSubject(subject);
            message.setText(body);

            mailSender.send(message);
        } catch (Exception ex) {
            log.error("Unable to send email to {} with subject {}", to, subject, ex);
        }
    }

    /**
     * Cette mÃ©thode construit le contenu HTML de l'email d'activation pharmacien.
     * Elle contient le lien d'activation envoyÃ© au propriÃ©taire.
     */
// Construit le contenu HTML de l'email d'activation pharmacien.
    private String buildActivationEmail(String ownerFullName, String pharmacyName, String activationLink) {
        return """
                <html>
                  <body style="font-family: Arial, sans-serif; color: #1f2937;">
                    <h2>Activation de votre compte pharmacien</h2>
                    <p>Bonjour %s,</p>
                    <p>Votre demande pour la pharmacie <strong>%s</strong> a ete validee.</p>
                    <p>Pour activer votre compte et definir votre mot de passe, cliquez sur le lien ci-dessous :</p>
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

    /**
     * Cette mÃ©thode construit le contenu HTML de l'email de refus pharmacie.
     * Elle affiche aussi le motif du refus.
     */
// Construit le contenu HTML de l'email de refus d'inscription pharmacie.
    private String buildRejectionEmail(String ownerFullName, String pharmacyName, String rejectionReason) {
        return """
                <html>
                  <body style="font-family: Arial, sans-serif; color: #1f2937;">
                    <h2>Refus de votre demande</h2>
                    <p>Bonjour %s,</p>
                    <p>Votre demande d'inscription pour la pharmacie <strong>%s</strong> n'a pas pu etre validee.</p>
                    <p><strong>Motif du refus :</strong></p>
                    <p style="padding:12px;background:#fef2f2;border:1px solid #fecaca;border-radius:8px;color:#991b1b;">
                      %s
                    </p>
                    <p>Vous pouvez corriger votre dossier puis soumettre une nouvelle demande si necessaire.</p>
                  </body>
                </html>
                """.formatted(ownerFullName, pharmacyName, rejectionReason);
    }

    /**
     * Cette mÃ©thode construit le contenu HTML de l'email d'activation assistant.
     * Elle contient le lien pour dÃ©finir le mot de passe.
     */
// Construit le contenu HTML de l'email d'activation assistant.
    private String buildAssistantActivationEmail(String assistantFullName, String pharmacyName, String activationLink) {
        return """
                <html>
                  <body style="font-family: Arial, sans-serif; color: #1f2937;">
                    <h2>Activation de votre compte assistant</h2>
                    <p>Bonjour %s,</p>
                    <p>Un compte assistant a ete prepare pour la pharmacie <strong>%s</strong>.</p>
                    <p>Pour definir votre mot de passe et activer votre compte, cliquez sur le lien ci-dessous :</p>
                    <p>
                      <a href="%s" style="display:inline-block;padding:12px 18px;background:#0ea5a4;color:white;text-decoration:none;border-radius:8px;">
                        Activer mon compte
                      </a>
                    </p>
                    <p>Ce lien est valable pendant <strong>48 heures</strong>.</p>
                  </body>
                </html>
                """.formatted(assistantFullName, pharmacyName, activationLink);
    }
    // Envoie l email de credentials pour un compte cree par admin.
    public void sendAdminCreatedAccountEmail(
            String toEmail,
            String fullName,
            String rawPassword
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Vos acces MedFinder");
            helper.setText(buildAdminCreatedAccountEmail(fullName, toEmail, rawPassword), true);

            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Erreur lors de l'envoi de l'email de creation admin vers {}", toEmail, e);
        }
    }

    // Construit le contenu HTML de l email envoye apres creation admin.
    private String buildAdminCreatedAccountEmail(String fullName, String email, String rawPassword) {
        return """
                <html>
                <body style="font-family: Arial, sans-serif; color: #1f2937;">
                    <h2>Votre compte MedFinder a ete cree</h2>
                    <p>Bonjour %s,</p>
                    <p>Un administrateur a cree votre compte.</p>
                    <p><strong>Email :</strong> %s</p>
                    <p><strong>Mot de passe :</strong> %s</p>
                    <p>Vous pourrez modifier votre mot de passe apres connexion depuis vos parametres.</p>
                </body>
                </html>
                """.formatted(fullName, email, rawPassword);
    }
}

