package pharmalink.app.shared.service;

import lombok.RequiredArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

	private final JavaMailSender mailSender;

	/**
	 * Sends account verification email.
	 */
	public void sendAccountVerificationEmail(String to, String from, String verificationLink) {
		String subject = "Verify your MedFinder account";
		String body = "Welcome to MedFinder. Click this link to verify your account: " + verificationLink;

		sendEmail(to, from, subject, body);
	}

	/**
	 * Sends password reset email.
	 */
	public void sendPasswordResetEmail(String to, String from, String resetLink) {
		String subject = "Reset your MedFinder password";
		String body = "You requested a password reset. Click this link to reset your password: " + resetLink;

		sendEmail(to, from, subject, body);
	}

	/**
	 * Sends a plain-text email.
	 */
	public void sendEmail(String to, String from, String subject, String body) {
		try {
			SimpleMailMessage message = new SimpleMailMessage();
			message.setTo(to);
			message.setFrom(from);
			message.setSubject(subject);
			message.setText(body);
			mailSender.send(message);
		} catch (Exception ex) {
			throw new IllegalStateException("Unable to send email.", ex);
		}
	}
}
