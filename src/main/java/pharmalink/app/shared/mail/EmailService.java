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
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setTo(to);
            helper.setFrom(from);
            helper.setSubject("Verify your MedFinder account");
            helper.setText(buildAccountVerificationEmail(verificationLink), true);

            mailSender.send(message);
        } catch (MessagingException ex) {
            log.error("Unable to send account verification email to {}", to, ex);
        }
    }

    /**
     * Cette mÃ©thode envoie un email de rÃ©initialisation du mot de passe.
     * Le contenu est envoyé en HTML avec un bouton d'action.
     */
// Envoie un email HTML de reinitialisation du mot de passe.
    @Async
    public void sendPasswordResetEmail(String to, String from, String resetLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setTo(to);
            helper.setFrom(from);
            helper.setSubject("Reset your MedFinder password");
            helper.setText(buildPasswordResetEmail(resetLink), true);

            mailSender.send(message);
        } catch (MessagingException ex) {
            log.error("Unable to send password reset email to {}", to, ex);
        }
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
        return buildEmailLayout(
                "Activation de votre compte pharmacien",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">
                          Votre demande pour la pharmacie <strong>%s</strong> a ete validee.
                        </p>
                        <p style="margin:0 0 28px;font-size:16px;line-height:1.7;">
                          Pour activer votre compte et definir votre mot de passe, cliquez sur le bouton ci-dessous :
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                ownerFullName,
                                pharmacyName,
                                buildActionButton(activationLink, "Activer mon compte"),
                                buildInfoCard("Ce lien est valable pendant <strong>48 heures</strong>."),
                                buildFallbackLink(activationLink)
                        )
        );
    }

    /**
     * Cette mÃ©thode construit le contenu HTML de l'email de refus pharmacie.
     * Elle affiche aussi le motif du refus.
     */
    // Construit le contenu HTML de l'email de refus d'inscription pharmacie.
    private String buildRejectionEmail(String ownerFullName, String pharmacyName, String rejectionReason) {
        return buildEmailLayout(
                "Refus de votre demande",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">
                          Votre demande d'inscription pour la pharmacie <strong>%s</strong> n'a pas pu etre validee.
                        </p>
                        <p style="margin:0 0 14px;font-size:15px;line-height:1.7;color:#334155;font-weight:700;">
                          Motif du refus
                        </p>
                        <div style="margin:0 0 24px;padding:16px 18px;background:#fef2f2;border:1px solid #fecaca;border-radius:12px;">
                          <p style="margin:0;font-size:14px;line-height:1.7;color:#991b1b;">%s</p>
                        </div>
                        %s
                        """
                        .formatted(
                                ownerFullName,
                                pharmacyName,
                                rejectionReason,
                                buildInfoCard("Vous pouvez corriger votre dossier puis soumettre une nouvelle demande si necessaire.")
                        )
        );
    }

    /**
     * Cette mÃ©thode construit le contenu HTML de l'email d'activation assistant.
     * Elle contient le lien pour dÃ©finir le mot de passe.
     */
    // Construit le contenu HTML de l'email d'activation assistant.
    private String buildAssistantActivationEmail(String assistantFullName, String pharmacyName, String activationLink) {
        return buildEmailLayout(
                "Activation de votre compte assistant",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">
                          Un compte assistant a ete prepare pour la pharmacie <strong>%s</strong>.
                        </p>
                        <p style="margin:0 0 28px;font-size:16px;line-height:1.7;">
                          Pour definir votre mot de passe et activer votre compte, cliquez sur le bouton ci-dessous :
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                assistantFullName,
                                pharmacyName,
                                buildActionButton(activationLink, "Activer mon compte"),
                                buildInfoCard("Ce lien est valable pendant <strong>48 heures</strong>."),
                                buildFallbackLink(activationLink)
                        )
        );
    }

    // Construit le contenu HTML de l email de verification de compte.
    private String buildAccountVerificationEmail(String verificationLink) {
        return buildEmailLayout(
                "Verification de votre compte",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">Bonjour,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">
                          Bienvenue sur MedFinder. Pour confirmer votre adresse email et activer votre compte, cliquez sur le bouton ci-dessous :
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                buildActionButton(verificationLink, "Verifier mon compte"),
                                buildInfoCard("Pour votre securite, ce lien doit etre utilise des sa reception."),
                                buildFallbackLink(verificationLink)
                        )
        );
    }

    // Construit le contenu HTML de l email de reinitialisation du mot de passe.
    private String buildPasswordResetEmail(String resetLink) {
        return buildEmailLayout(
                "Reinitialisation de votre mot de passe",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">Bonjour,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">
                          Nous avons recu une demande de reinitialisation de votre mot de passe MedFinder.
                        </p>
                        <p style="margin:0 0 28px;font-size:16px;line-height:1.7;">
                          Pour definir un nouveau mot de passe, cliquez sur le bouton ci-dessous :
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                buildActionButton(resetLink, "Reinitialiser mon mot de passe"),
                                buildInfoCard("Ce lien est valable pendant <strong>24 heures</strong>. Si vous n'etes pas a l'origine de cette demande, vous pouvez ignorer cet email en toute securite."),
                                buildFallbackLink(resetLink)
                        )
        );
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
        return buildEmailLayout(
                "Votre compte MedFinder a ete cree",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;">
                          Un administrateur a cree votre compte MedFinder.
                        </p>
                        <div style="margin:0 0 24px;padding:18px;background:#f8fafc;border:1px solid #dbe7f0;border-radius:12px;">
                          <p style="margin:0 0 10px;font-size:14px;line-height:1.7;color:#334155;"><strong>Email :</strong> %s</p>
                          <p style="margin:0;font-size:14px;line-height:1.7;color:#334155;"><strong>Mot de passe :</strong> %s</p>
                        </div>
                        %s
                        """
                        .formatted(
                                fullName,
                                email,
                                rawPassword,
                                buildInfoCard("Nous vous recommandons de modifier votre mot de passe apres votre premiere connexion.")
                        )
        );
    }

    private String buildEmailLayout(String title, String content) {
        return """
                <html>
                  <body style="margin:0;padding:24px;background:#f3f7fb;font-family:Arial,sans-serif;color:#1f2937;">
                    <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:640px;margin:0 auto;background:#ffffff;border-radius:18px;overflow:hidden;border:1px solid #dbe7f0;">
                      <tr>
                        <td style="padding:24px 32px;background:linear-gradient(135deg,#0ea5a4 0%%,#0f766e 100%%);color:#ffffff;">
                          <p style="margin:0 0 8px;font-size:13px;letter-spacing:1.2px;text-transform:uppercase;opacity:0.9;">MedFinder</p>
                          <h2 style="margin:0;font-size:28px;line-height:1.2;">%s</h2>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:32px;">
                          %s
                        </td>
                      </tr>
                    </table>
                  </body>
                </html>
                """.formatted(title, content);
    }

    private String buildActionButton(String link, String label) {
        return """
                <p style="margin:0 0 28px;">
                  <a href="%s" style="display:inline-block;padding:14px 24px;background:#0ea5a4;color:#ffffff;text-decoration:none;border-radius:10px;font-weight:700;font-size:15px;">
                    %s
                  </a>
                </p>
                """.formatted(link, label);
    }

    private String buildInfoCard(String message) {
        return """
                <div style="margin:0 0 24px;padding:16px 18px;background:#f8fafc;border:1px solid #dbe7f0;border-radius:12px;">
                  <p style="margin:0;font-size:14px;line-height:1.7;color:#475569;">
                    %s
                  </p>
                </div>
                """.formatted(message);
    }

    private String buildFallbackLink(String link) {
        return """
                <p style="margin:0;font-size:13px;line-height:1.7;color:#64748b;">
                  Si le bouton ne fonctionne pas, copiez et collez ce lien dans votre navigateur :
                </p>
                <p style="margin:12px 0 0;font-size:13px;line-height:1.7;word-break:break-all;color:#0f766e;">
                  %s
                </p>
                """.formatted(link);
    }
}

