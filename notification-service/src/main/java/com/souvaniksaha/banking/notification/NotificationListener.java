package com.souvaniksaha.banking.notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
@Component
public class NotificationListener {
    private static final Logger log=LoggerFactory.getLogger(NotificationListener.class);
    @KafkaListener(topics="banking.transactions",groupId="notification-service")
    public void onTransaction(String event) {
        log.info("Dispatching transaction notification event={}",event);
    }
}
