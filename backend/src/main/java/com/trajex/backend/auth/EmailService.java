package com.trajex.backend.auth;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9_-]{43}");

    private final JavaMailSender mailSender;
    private final String senderEmail;
    private final String lifetime;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from:${spring.mail.username}}") String senderEmail,
            @Value("${app.password-reset.expiration}") long expirationSeconds) {

        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException("Reset expiration must be positive");
        }

        this.mailSender = mailSender;
        this.senderEmail = senderEmail;
        this.lifetime = formatLifetime(expirationSeconds);
    }

    public void sendPasswordResetEmail(String recipientEmail, String resetToken) {
        if (resetToken == null || !TOKEN.matcher(resetToken).matches()) {
            throw new IllegalArgumentException("Invalid reset token format");
        }

        MimeMessage message = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, true, StandardCharsets.UTF_8.name());

            helper.setValidateAddresses(true);
            helper.setFrom(senderEmail);
            helper.setTo(recipientEmail);
            helper.setSubject("Reset your TRAJEX password");
            helper.setText(plainText(resetToken), html(resetToken));

        } catch (MessagingException ex) {
            throw new MailPreparationException("Could not prepare reset email", ex);
        }

        mailSender.send(message);
    }

    private static String formatLifetime(long seconds) {
        if (seconds % 60 == 0) {
            long minutes = seconds / 60;
            return minutes + (minutes == 1 ? " minute" : " minutes");
        }
        return seconds + (seconds == 1 ? " second" : " seconds");
    }

    private String plainText(String token) {
        return """
                TRAJEX | Account security

                Reset your password

                Copy the entire code into the reset token field on TRAJEX.
                Then choose a new password.

                %s

                This code works once and expires %s after it was issued.
                Never share it with anyone, including TRAJEX support.

                Didn't request a reset? Ignore this email. Your password is unchanged.

                Team TRAJEX
                """.formatted(token, lifetime);
    }

    private String html(String token) {
        return """
                <!doctype html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <title>Reset your TRAJEX password</title>
                </head>
                <body style="margin:0;background:#f3f2fa;font-family:Arial,sans-serif;color:#242334;">
                  <div style="display:none;max-height:0;overflow:hidden;opacity:0;">
                    Use this one-time code to reset your TRAJEX password.
                  </div>
                  <table role="presentation" width="100%" cellpadding="0" cellspacing="0">
                    <tr><td align="center" style="padding:30px 12px;">
                      <table role="presentation" width="100%" cellpadding="0" cellspacing="0"
                             style="max-width:560px;background:#ffffff;border-radius:20px;">
                        <tr>
                          <td style="background:#514397;border-radius:20px 20px 0 0;padding:26px 24px;">
                            <div style="color:#ffffff;font-size:27px;font-weight:bold;letter-spacing:-1px;">
                              TRAJEX<span style="color:#95f2ce;">.</span>
                            </div>
                            <div style="margin-top:8px;color:#e4dfff;font-size:11px;letter-spacing:2px;">
                              ACCOUNT SECURITY
                            </div>
                          </td>
                        </tr>
                        <tr><td style="padding:28px 24px;">
                          <h1 style="margin:0 0 14px;font-size:26px;line-height:32px;">
                            Reset your password
                          </h1>
                          <p style="margin:0 0 22px;color:#535267;font-size:16px;line-height:25px;">
                            Copy the entire code into the reset token field on TRAJEX.
                            Then choose a new password.
                          </p>
                          <div style="padding:20px 14px;background:#f3f0ff;border:1px solid #ded7fc;
                                      border-radius:14px;text-align:center;">
                            <div style="font-size:11px;font-weight:bold;letter-spacing:1.5px;color:#56469b;">
                              YOUR ONE-TIME CODE
                            </div>
                            <div style="margin:14px 0;font:bold 16px/25px 'Courier New',monospace;
                                        color:#302460;word-break:break-all;overflow-wrap:anywhere;">{{TOKEN}}</div>
                            <div style="color:#514397;font-size:14px;">
                              Expires <strong>{{LIFETIME}}</strong> after issue
                            </div>
                          </div>
                          <p style="margin:22px 0;color:#535267;font-size:15px;line-height:23px;">
                            <strong>Keep this code private.</strong>
                            TRAJEX support will never ask you to share it.
                          </p>
                          <div style="border-top:1px solid #e6e4ef;padding-top:18px;
                                      color:#646277;font-size:14px;line-height:22px;">
                            <strong>Didn't request a reset?</strong><br>
                            Ignore this email. Your password is unchanged.
                          </div>
                        </td></tr>
                      </table>
                      <p style="margin:20px 0 0;color:#66627d;font-size:13px;line-height:21px;">
                        <strong>Team TRAJEX</strong><br>
                        Your AI-powered roadmap to becoming job-ready.
                      </p>
                    </td></tr>
                  </table>
                </body>
                </html>
                """.replace("{{TOKEN}}", token)
                   .replace("{{LIFETIME}}", lifetime);
    }
}