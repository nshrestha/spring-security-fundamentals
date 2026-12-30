package com.souvaniksaha.banking.transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
interface TransactionRepository extends JpaRepository<BankTransaction,UUID> {
    Optional<BankTransaction> findByIdempotencyKey(String idempotencyKey);
    List<BankTransaction> findAllByOrderByCreatedAtDesc();
}
