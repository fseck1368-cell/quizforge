package com.quizforge.service;

import com.quizforge.model.Quiz;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendExamLink(String toEmail, String studentName, Quiz quiz, String baseUrl) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(toEmail);
            helper.setSubject("QuizForge - Vous avez un nouvel examen: " + quiz.getTitle());

            String examUrl = baseUrl + "/exam/share/" + quiz.getShareToken();

            String htmlContent = """
                <div style="font-family: Arial, sans-serif; max-width: 600px; margin: 0 auto; padding: 20px;">
                    <div style="background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); padding: 20px; border-radius: 10px 10px 0 0;">
                        <h1 style="color: white; margin: 0;">QuizForge</h1>
                    </div>
                    <div style="background: #f9f9f9; padding: 30px; border-radius: 0 0 10px 10px; border: 1px solid #eee;">
                        <p>Bonjour <strong>%s</strong>,</p>
                        <p>Un examen vous a ete assigne :</p>
                        <div style="background: white; padding: 15px; border-radius: 8px; margin: 20px 0; border-left: 4px solid #667eea;">
                            <h3 style="margin: 0 0 5px 0;">%s</h3>
                            <p style="margin: 0; color: #666;">Sujet: %s</p>
                            <p style="margin: 5px 0 0 0; color: #666;">Nombre de questions: %d</p>
                        </div>
                        <a href="%s" style="display: inline-block; background: linear-gradient(135deg, #667eea 0%%, #764ba2 100%%); color: white; padding: 12px 30px; text-decoration: none; border-radius: 5px; font-weight: bold;">
                            Commencer l'examen
                        </a>
                        <p style="margin-top: 20px; color: #999; font-size: 12px;">
                            Si le bouton ne fonctionne pas, copiez ce lien dans votre navigateur:<br>
                            <a href="%s">%s</a>
                        </p>
                    </div>
                </div>
                """.formatted(
                    studentName != null ? studentName : toEmail,
                    quiz.getTitle(),
                    quiz.getSubject(),
                    quiz.getQuestions().size(),
                    examUrl,
                    examUrl,
                    examUrl
                );

            helper.setText(htmlContent, true);
            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Erreur lors de l'envoi de l'email: " + e.getMessage(), e);
        }
    }
}
