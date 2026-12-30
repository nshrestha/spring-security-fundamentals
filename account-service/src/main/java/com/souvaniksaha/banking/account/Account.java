package com.souvaniksaha.banking.account;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
@Entity @Table(name="accounts")
public class Account {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(nullable=false) private UUID ownerId;
    @Column(nullable=false, unique=true) private String accountNumber;
    @Column(nullable=false, precision=19, scale=2) private BigDecimal balance=BigDecimal.ZERO;
    @Column(nullable=false) private String status="ACTIVE";
    protected Account(){}
    public Account(UUID ownerId,String accountNumber){this.ownerId=ownerId;this.accountNumber=accountNumber;}
    public UUID getId(){return id;} public UUID getOwnerId(){return ownerId;} public String getAccountNumber(){return accountNumber;} public BigDecimal getBalance(){return balance;} public String getStatus(){return status;}
    public boolean canDebit(BigDecimal amount){return balance.compareTo(amount)>=0;}
    public synchronized void credit(BigDecimal amount){balance=balance.add(amount);}
    public synchronized void debit(BigDecimal amount){if(balance.compareTo(amount)<0)throw new IllegalArgumentException("Insufficient funds");balance=balance.subtract(amount);}
}
