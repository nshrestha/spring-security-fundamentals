package com.souvaniksaha.banking.transaction;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
@Entity @Table(name="transactions")
public class BankTransaction {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(nullable=false) private UUID sourceAccountId;
    @Column(nullable=false) private UUID destinationAccountId;
    @Column(nullable=false, precision=19, scale=2) private BigDecimal amount;
    @Column(nullable=false) private String idempotencyKey;
    @Column(nullable=false) private String requestFingerprint;
    @Column(nullable=false) private String status="PENDING";
    @Column(nullable=false) private Instant createdAt=Instant.now();
    protected BankTransaction(){}
    public BankTransaction(UUID source,UUID destination,BigDecimal amount,String idempotencyKey,String requestFingerprint){this.sourceAccountId=source;this.destinationAccountId=destination;this.amount=amount;this.idempotencyKey=idempotencyKey;this.requestFingerprint=requestFingerprint;}
    public UUID getId(){return id;} public UUID getSourceAccountId(){return sourceAccountId;} public UUID getDestinationAccountId(){return destinationAccountId;} public BigDecimal getAmount(){return amount;} public String getIdempotencyKey(){return idempotencyKey;} public String getRequestFingerprint(){return requestFingerprint;} public String getStatus(){return status;}
    public Instant getCreatedAt(){return createdAt;}
    /** Moves a PENDING transaction to its final outcome. Other states are left unchanged so redelivered settlements are harmless. */
    public void settle(String outcome){
        if(!"PENDING".equals(status)) return;
        if(!"COMPLETED".equals(outcome) && !"REJECTED".equals(outcome)) throw new IllegalArgumentException("Unsupported settlement status: "+outcome);
        status=outcome;
    }
}
