package com.souvaniksaha.banking.account;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.souvaniksaha.banking.common.BankingTopics;
import com.souvaniksaha.banking.common.DomainEvent;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AccountServiceApplicationTests {
    @LocalServerPort
    int port;

    @Autowired
    AccountRepository accounts;

    @Autowired
    AccountEventListener listener;

    @MockitoBean
    KafkaTemplate<String, Object> kafka;

    @BeforeEach
    void resetKafka() {
        clearInvocations(kafka);
    }

    @Test
    void appliesEachTransferEventOnlyOnce() {
        Account source = account(new BigDecimal("100.00"));
        Account destination = account(BigDecimal.ZERO);
        Map<String, Object> event = transferEvent(UUID.randomUUID().toString(), source, destination, "30.00");

        listener.applyTransfer(event);
        listener.applyTransfer(event);

        assertThat(accounts.findById(source.getId()).orElseThrow().getBalance()).isEqualByComparingTo("70.00");
        assertThat(accounts.findById(destination.getId()).orElseThrow().getBalance()).isEqualByComparingTo("30.00");
        verify(kafka, times(1)).send(eq(BankingTopics.SETTLEMENTS), anyString(), any());
    }

    @Test
    void rejectsOverdraftWithoutChangingBalances() {
        Account source = account(new BigDecimal("20.00"));
        Account destination = account(BigDecimal.ZERO);

        listener.applyTransfer(transferEvent(UUID.randomUUID().toString(), source, destination, "50.00"));

        assertThat(accounts.findById(source.getId()).orElseThrow().getBalance()).isEqualByComparingTo("20.00");
        assertThat(accounts.findById(destination.getId()).orElseThrow().getBalance()).isEqualByComparingTo("0.00");
        ArgumentCaptor<Object> settlement = ArgumentCaptor.forClass(Object.class);
        verify(kafka).send(eq(BankingTopics.SETTLEMENTS), anyString(), settlement.capture());
        @SuppressWarnings("unchecked")
        Map<String, Object> payload = (Map<String, Object>) ((DomainEvent<?>) settlement.getValue()).payload();
        assertEquals("REJECTED", payload.get("status"));
    }

    private Account account(BigDecimal opening) {
        Account account = new Account(UUID.randomUUID(), "ACC-" + UUID.randomUUID());
        if (opening.signum() > 0) {
            account.credit(opening);
        }
        return accounts.save(account);
    }

    private static Map<String, Object> transferEvent(String eventId, Account source, Account destination, String amount) {
        Map<String, Object> payload = Map.of(
                "id", UUID.randomUUID().toString(),
                "sourceAccountId", source.getId().toString(),
                "destinationAccountId", destination.getId().toString(),
                "amount", amount,
                "status", "PENDING");
        return Map.of("eventId", eventId, "eventType", "TransactionRequested", "payload", payload,
                "correlationId", "test", "aggregateId", "test", "occurredAt", Instant.now().toString());
    }

    @Test
    void exposesAccountApiDocumentation() throws Exception {
        HttpResponse<String> docs = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v3/api-docs")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("/api/v1/accounts"));
    }
}
