package com.financial.www.service;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // Send profit prediction email
    public void sendPredictionEmail(String toEmail, double predictedProfit) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("Your Predicted Profit Result");
        message.setText("Hello,\n\nYour predicted profit is: $" + String.format("%.2f", predictedProfit) + 
                        "\n\nRegards,\nFinancial Prediction Team");
        mailSender.send(message);
    }
}
