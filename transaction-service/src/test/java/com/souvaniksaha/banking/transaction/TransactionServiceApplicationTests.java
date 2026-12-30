package com.souvaniksaha.banking.transaction;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class TransactionServiceApplicationTests {
    @LocalServerPort
    int port;

    @MockitoBean
    KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    TransactionRepository transactions;

    @Autowired
    TransactionSettlementListener settlementListener;

    @Test
    void exposesTransferApiDocumentation() throws Exception {
        HttpResponse<String> docs = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v3/api-docs")).build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, docs.statusCode());
        assertTrue(docs.body().contains("/api/v1/transactions/transfer"));
    }

    @Test
    void rejectsReusedIdempotencyKeyWithDifferentBody() throws Exception {
        String key = "key-" + UUID.randomUUID();
        String first = "{\"sourceAccountId\":\"" + UUID.randomUUID() + "\",\"destinationAccountId\":\"" + UUID.randomUUID()
                + "\",\"amount\":10.00,\"idempotencyKey\":\"" + key + "\"}";
        String changed = first.replace("10.00", "11.00");

        assertEquals(201, post(first).statusCode());
        assertEquals(409, post(changed).statusCode());
    }

    @Test
    void keepsSettlementOutcomeFinal() {
        var transaction = transactions.saveAndFlush(new BankTransaction(
                UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("5.00"), "settle-" + UUID.randomUUID(), "fingerprint"));
        UUID id = transaction.getId();

        settlementListener.applySettlement(settlement(id, "REJECTED"));
        settlementListener.applySettlement(settlement(id, "COMPLETED"));

        assertEquals("REJECTED", transactions.findById(id).orElseThrow().getStatus());
    }

    private HttpResponse<String> post(String body) throws Exception {
        return HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/transactions/transfer"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static Map<String, Object> settlement(UUID transactionId, String status) {
        return Map.of("payload", Map.of("transactionId", transactionId.toString(), "status", status));
    }
}
