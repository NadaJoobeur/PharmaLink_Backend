package pharmalink.app.shared.mail;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Centralise l'envoi des e-mails applicatifs et la construction de leurs contenus.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    // Envoie l'e-mail d'activation du compte pharmacien proprietaire.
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
            log.error("Erreur lors de l'envoi de l'e-mail d'activation vers {}", toEmail, e);
        }
    }

    // Envoie l'e-mail de refus d'une demande pharmacie.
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
            log.error("Erreur lors de l'envoi de l'e-mail de refus vers {}", toEmail, e);
        }
    }

    // Envoie l'e-mail d'activation du compte assistant.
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
            log.error("Erreur lors de l'envoi de l'e-mail d'activation assistant vers {}", toEmail, e);
        }
    }

    // Envoie un e-mail HTML de verification de compte.
    @Async
    public void sendAccountVerificationEmail(String to, String from, String verificationLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setTo(to);
            helper.setFrom(from);
            helper.setSubject("V\u00E9rification de votre compte MedFinder");
            helper.setText(buildAccountVerificationEmail(verificationLink), true);

            mailSender.send(message);
        } catch (MessagingException ex) {
            log.error("Unable to send account verification email to {}", to, ex);
        }
    }

    // Envoie un e-mail HTML de reinitialisation du mot de passe.
    @Async
    public void sendPasswordResetEmail(String to, String from, String resetLink) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");

            helper.setTo(to);
            helper.setFrom(from);
            helper.setSubject("R\u00E9initialisation de votre mot de passe MedFinder");
            helper.setText(buildPasswordResetEmail(resetLink), true);

            mailSender.send(message);
        } catch (MessagingException ex) {
            log.error("Unable to send password reset email to {}", to, ex);
        }
    }

    // Envoie un e-mail texte brut a partir des parametres fournis.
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

    // Construit le contenu HTML de l'e-mail d'activation pharmacien.
    private String buildActivationEmail(String ownerFullName, String pharmacyName, String activationLink) {
        return buildEmailLayout(
                "Activation de votre compte pharmacien",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#0f172a;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Votre demande pour la pharmacie <strong>%s</strong> a &eacute;t&eacute; valid&eacute;e.
                        </p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Pour activer votre compte et d&eacute;finir votre mot de passe, cliquez sur le bouton ci-dessous.
                        </p>
                        <p style="margin:0 0 28px;font-size:15px;line-height:1.7;color:#475569;">
                          Une fois l&rsquo;activation termin&eacute;e, vous pourrez vous connecter avec votre adresse e-mail et acc&eacute;der &agrave; votre espace pharmacien.
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                ownerFullName,
                                pharmacyName,
                                buildActionButton(activationLink, "Activer mon compte"),
                                buildInfoCard("Ce lien d&rsquo;activation est valable pendant <strong>48 heures</strong>."),
                                buildFallbackLink(activationLink)
                        )
        );
    }

    // Construit le contenu HTML de l'e-mail de refus d'inscription pharmacie.
    private String buildRejectionEmail(String ownerFullName, String pharmacyName, String rejectionReason) {
        return buildEmailLayout(
                "Refus de votre demande",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#0f172a;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Votre demande d&rsquo;inscription pour la pharmacie <strong>%s</strong> n&rsquo;a pas pu &ecirc;tre valid&eacute;e.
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
                                buildInfoCard("Vous pouvez corriger votre dossier puis soumettre une nouvelle demande si n&eacute;cessaire.")
                        )
        );
    }

    // Construit le contenu HTML de l'e-mail d'activation assistant.
    private String buildAssistantActivationEmail(String assistantFullName, String pharmacyName, String activationLink) {
        return buildEmailLayout(
                "Activation de votre compte assistant",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#0f172a;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Un compte assistant a &eacute;t&eacute; cr&eacute;&eacute; pour vous au sein de la pharmacie <strong>%s</strong>.
                        </p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Pour d&eacute;finir votre mot de passe et activer votre compte, cliquez sur le bouton ci-dessous.
                        </p>
                        <p style="margin:0 0 28px;font-size:15px;line-height:1.7;color:#475569;">
                          Une fois l&rsquo;activation termin&eacute;e, vous pourrez vous connecter avec votre adresse e-mail et commencer &agrave; utiliser votre espace assistant.
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                assistantFullName,
                                pharmacyName,
                                buildActionButton(activationLink, "Activer mon compte"),
                                buildInfoCard("Ce lien d&rsquo;activation est valable pendant <strong>48 heures</strong>."),
                                buildFallbackLink(activationLink)
                        )
        );
    }

    // Construit le contenu HTML de l'e-mail de verification de compte.
    private String buildAccountVerificationEmail(String verificationLink) {
        return buildEmailLayout(
                "V\u00E9rification de votre compte",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#0f172a;">Bonjour,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Bienvenue sur MedFinder. Pour confirmer votre adresse e-mail et activer votre compte, cliquez sur le bouton ci-dessous.
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                buildActionButton(verificationLink, "V\u00E9rifier mon compte"),
                                buildInfoCard("Pour votre s\u00E9curit\u00E9, ce lien doit \u00EAtre utilis\u00E9 d\u00E8s sa r\u00E9ception."),
                                buildFallbackLink(verificationLink)
                        )
        );
    }

    // Construit le contenu HTML de l'e-mail de reinitialisation du mot de passe.
    private String buildPasswordResetEmail(String resetLink) {
        return buildEmailLayout(
                "R\u00E9initialisation de votre mot de passe",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#0f172a;">Bonjour,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Nous avons re&ccedil;u une demande de r&eacute;initialisation de votre mot de passe MedFinder.
                        </p>
                        <p style="margin:0 0 28px;font-size:16px;line-height:1.7;color:#334155;">
                          Pour d&eacute;finir un nouveau mot de passe, cliquez sur le bouton ci-dessous.
                        </p>
                        %s
                        %s
                        %s
                        """
                        .formatted(
                                buildActionButton(resetLink, "R\u00E9initialiser mon mot de passe"),
                                buildInfoCard("Ce lien est valable pendant <strong>24 heures</strong>. Si vous n&rsquo;&ecirc;tes pas &agrave; l&rsquo;origine de cette demande, vous pouvez ignorer cet e-mail en toute s&eacute;curit&eacute;."),
                                buildFallbackLink(resetLink)
                        )
        );
    }

    // Envoie l'e-mail d'acces pour un compte cree par admin.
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
            helper.setSubject("Vos acc\u00E8s MedFinder");
            helper.setText(buildAdminCreatedAccountEmail(fullName, toEmail, rawPassword), true);

            mailSender.send(message);
        } catch (MessagingException e) {
            log.error("Erreur lors de l'envoi de l'e-mail de creation admin vers {}", toEmail, e);
        }
    }

    // Construit le contenu HTML de l'e-mail envoye apres creation admin.
    private String buildAdminCreatedAccountEmail(String fullName, String email, String rawPassword) {
        return buildEmailLayout(
                "Votre compte MedFinder a \u00E9t\u00E9 cr\u00E9\u00E9",
                """
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#0f172a;">Bonjour %s,</p>
                        <p style="margin:0 0 16px;font-size:16px;line-height:1.7;color:#334155;">
                          Un administrateur a cr&eacute;&eacute; votre compte MedFinder.
                        </p>
                        <div style="margin:0 0 24px;padding:18px;background:#f8fafc;border:1px solid #dbe7f0;border-radius:12px;">
                          <p style="margin:0 0 10px;font-size:14px;line-height:1.7;color:#334155;"><strong>E-mail :</strong> %s</p>
                          <p style="margin:0;font-size:14px;line-height:1.7;color:#334155;"><strong>Mot de passe :</strong> %s</p>
                        </div>
                        %s
                        """
                        .formatted(
                                fullName,
                                email,
                                rawPassword,
                                buildInfoCard("Nous vous recommandons de modifier votre mot de passe apr&egrave;s votre premi&egrave;re connexion.")
                        )
        );
    }

    private String buildEmailLayout(String title, String content) {
        return """
                <html>
                  <body style="margin:0;padding:24px;background:#f3f7fb;font-family:Arial,sans-serif;color:#1f2937;">
                    <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" style="max-width:640px;margin:0 auto;background:#ffffff;border-radius:18px;overflow:hidden;border:1px solid #dbe7f0;box-shadow:0 20px 45px rgba(15,23,42,0.08);">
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
                  <a href="%s" style="display:inline-block;padding:14px 24px;background:#0ea5a4;color:#ffffff;text-decoration:none;border-radius:10px;font-weight:700;font-size:15px;box-shadow:0 10px 24px rgba(14,165,164,0.25);">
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
