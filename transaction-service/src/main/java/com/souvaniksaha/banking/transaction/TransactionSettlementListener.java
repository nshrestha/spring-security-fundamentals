package com.souvaniksaha.banking.transaction;

import com.souvaniksaha.banking.common.BankingTopics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Component
class TransactionSettlementListener {
    private final TransactionRepository transactions;

    TransactionSettlementListener(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    @KafkaListener(topics = BankingTopics.SETTLEMENTS, groupId = "transaction-service")
    @Transactional
    void applySettlement(Map<String, Object> event) {
        if (!(event.get("payload") instanceof Map<?, ?> settlement)) {
            return;
        }
        UUID transactionId = UUID.fromString(settlement.get("transactionId").toString());
        String status = settlement.get("status").toString();
        transactions.findById(transactionId).ifPresent(transaction -> transaction.settle(status));
    }
}
