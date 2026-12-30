package com.souvaniksaha.banking.account;

import com.souvaniksaha.banking.common.BankingTopics;
import com.souvaniksaha.banking.common.DomainEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

@Component
public class AccountEventListener {
    private final AccountRepository accounts;
    private final ProcessedEventRepository processedEvents;
    private final KafkaTemplate<String, Object> kafka;

    public AccountEventListener(AccountRepository accounts, ProcessedEventRepository processedEvents,
                                KafkaTemplate<String, Object> kafka) {
        this.accounts = accounts;
        this.processedEvents = processedEvents;
        this.kafka = kafka;
    }

    @KafkaListener(topics = BankingTopics.TRANSACTIONS, groupId = "account-service")
    @Transactional
    public void applyTransfer(Map<String, Object> event) {
        String eventId = event.get("eventId").toString();
        if (processedEvents.existsById(eventId)) {
            return;
        }
        if (!(event.get("payload") instanceof Map<?, ?> transfer)) {
            return;
        }
        UUID transactionId = UUID.fromString(transfer.get("id").toString());
        UUID sourceId = UUID.fromString(transfer.get("sourceAccountId").toString());
        UUID destinationId = UUID.fromString(transfer.get("destinationAccountId").toString());
        BigDecimal amount = new BigDecimal(transfer.get("amount").toString());

        Settlement settlement = settle(sourceId, destinationId, amount);
        processedEvents.save(new ProcessedEvent(eventId, Instant.now()));
        publishSettlementAfterCommit(transactionId, event.get("correlationId"), settlement);
    }

    private Settlement settle(UUID sourceId, UUID destinationId, BigDecimal amount) {
        // Lock in ascending id order so opposing transfers cannot deadlock each other.
        Map<UUID, Account> locked = new HashMap<>();
        Stream.of(sourceId, destinationId).sorted().distinct()
                .forEach(id -> accounts.findByIdForUpdate(id).ifPresent(account -> locked.put(id, account)));

        Account source = locked.get(sourceId);
        Account destination = locked.get(destinationId);
        if (source == null || destination == null) {
            return new Settlement("REJECTED", "Account not found");
        }
        if (!source.canDebit(amount)) {
            return new Settlement("REJECTED", "Insufficient funds");
        }
        source.debit(amount);
        destination.credit(amount);
        return new Settlement("COMPLETED", "Settled");
    }

    private void publishSettlementAfterCommit(UUID transactionId, Object correlationId, Settlement settlement) {
        Map<String, Object> payload = Map.of(
                "transactionId", transactionId.toString(),
                "status", settlement.status(),
                "reason", settlement.reason());
        var event = new DomainEvent<>(UUID.randomUUID().toString(), "TransactionSettled",
                transactionId.toString(), String.valueOf(correlationId), Instant.now(), payload);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                kafka.send(BankingTopics.SETTLEMENTS, transactionId.toString(), event);
            }
        });
    }

    private record Settlement(String status, String reason) {
    }
}
