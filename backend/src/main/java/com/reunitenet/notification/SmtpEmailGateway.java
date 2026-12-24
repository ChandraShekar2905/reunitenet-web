package com.reunitenet.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Adapter pattern - adapts Spring's JavaMailSender to EmailGatewayAPI. Spring Boot builds the sender from the
 * spring.mail.* settings. (The legacy adapter spoke SMTP over sockets itself.)
 */
@Component
@ConditionalOnProperty(name = "reunitenet.email.delivery", havingValue = "smtp")
public class SmtpEmailGateway implements EmailGatewayAPI {
    private final JavaMailSender mail;
    private final String from;

    public SmtpEmailGateway(JavaMailSender mail, @Value("${reunitenet.email.from}") String from) {
        this.mail = mail;
        this.from = from;
    }

    @Override
    public void send(String toAddress, String subject, String body) {
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(from);
        m.setTo(toAddress);
        m.setSubject(subject);
        m.setText(body);
        mail.send(m);
    }

    @Override public String getName() { return "SMTP"; }
}
