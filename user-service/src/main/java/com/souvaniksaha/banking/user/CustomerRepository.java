package com.souvaniksaha.banking.user;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
interface CustomerRepository extends JpaRepository<Customer, UUID> {}
