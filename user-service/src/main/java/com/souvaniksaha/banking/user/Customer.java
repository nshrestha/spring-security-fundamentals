package com.souvaniksaha.banking.user;
import jakarta.persistence.*;
import java.util.UUID;
@Entity
@Table(name = "customers")
public class Customer {
    @Id @GeneratedValue(strategy = GenerationType.UUID) private UUID id;
    @Column(nullable=false) private String fullName;
    @Column(unique=true, nullable=false) private String email;
    private String phone;
    @Column(nullable=false) private String status = "PENDING";
    protected Customer() {}
    public Customer(String fullName, String email, String phone) { this.fullName=fullName; this.email=email; this.phone=phone; }
    public UUID getId(){return id;} public String getFullName(){return fullName;} public String getEmail(){return email;} public String getPhone(){return phone;} public String getStatus(){return status;}
}
