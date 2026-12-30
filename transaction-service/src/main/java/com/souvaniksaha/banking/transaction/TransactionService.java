package com.souvaniksaha.banking.transaction;

import com.souvaniksaha.banking.common.BankingTopics;
import com.souvaniksaha.banking.common.DomainEvent;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Service
class TransactionService {
    private final TransactionRepository transactions;
    private final KafkaTemplate<String, Object> kafka;

    TransactionService(TransactionRepository transactions, KafkaTemplate<String, Object> kafka) {
        this.transactions = transactions;
        this.kafka = kafka;
    }

    @Transactional
    BankTransaction transfer(UUID sourceAccountId, UUID destinationAccountId, BigDecimal amount, String idempotencyKey) {
        BigDecimal normalizedAmount = amount.setScale(2, RoundingMode.UNNECESSARY);
        String fingerprint = sourceAccountId + "|" + destinationAccountId + "|" + normalizedAmount.toPlainString();

        var existing = transactions.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            if (!existing.get().getRequestFingerprint().equals(fingerprint)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used with a different request");
            }
            return existing.get();
        }

        BankTransaction transaction = transactions.saveAndFlush(new BankTransaction(
                sourceAccountId, destinationAccountId, normalizedAmount, idempotencyKey, fingerprint));
        publishAfterCommit(transaction);
        return transaction;
    }

    private void publishAfterCommit(BankTransaction transaction) {
        // The event id is the transaction id, so a re-delivered request is recognised as a duplicate downstream.
        String transactionId = transaction.getId().toString();
        Map<String, Object> payload = Map.of(
                "id", transactionId,
                "sourceAccountId", transaction.getSourceAccountId().toString(),
                "destinationAccountId", transaction.getDestinationAccountId().toString(),
                "amount", transaction.getAmount(),
                "status", transaction.getStatus());
        var event = new DomainEvent<>(transactionId, "TransactionRequested", transactionId,
                transaction.getIdempotencyKey(), Instant.now(), payload);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                kafka.send(BankingTopics.TRANSACTIONS, transactionId, event);
            }
        });
    }
}
