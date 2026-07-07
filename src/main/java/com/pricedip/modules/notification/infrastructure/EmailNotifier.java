package com.pricedip.modules.notification.infrastructure;

import com.pricedip.modules.notification.application.AlertMessages;
import com.pricedip.modules.notification.application.Notifier;

import com.pricedip.modules.notification.domain.Alert;
import com.pricedip.modules.product.domain.Product;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

public class EmailNotifier implements Notifier {

    private final JavaMailSender mailSender;
    private final String from;
    private final String to;
    private final AlertMessages messages;

    public EmailNotifier(JavaMailSender mailSender, String from, String to, AlertMessages messages) {
        this.mailSender = mailSender;
        this.from = from;
        this.to = to;
        this.messages = messages;
    }

    @Override
    public void notify(Product product, Alert alert) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("[PriceDip] " + messages.subject(product, alert));
        message.setText(messages.body(product, alert));
        mailSender.send(message);
    }

    @Override
    public String channelName() {
        return "email";
    }
}
