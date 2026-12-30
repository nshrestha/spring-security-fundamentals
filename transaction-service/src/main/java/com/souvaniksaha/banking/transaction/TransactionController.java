package com.souvaniksaha.banking.transaction;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/transactions")
class TransactionController {
    private final TransactionRepository transactions;
    private final TransactionService transactionService;
    TransactionController(TransactionRepository transactions,TransactionService transactionService){this.transactions=transactions;this.transactionService=transactionService;}
    record TransferRequest(@NotNull UUID sourceAccountId,@NotNull UUID destinationAccountId,@NotNull @Positive @Digits(integer=17,fraction=2) BigDecimal amount,@NotBlank @Size(max=128) String idempotencyKey){}
    record TransactionResponse(UUID id,UUID sourceAccountId,UUID destinationAccountId,BigDecimal amount,String status){}
    @PostMapping("/transfer") @ResponseStatus(HttpStatus.CREATED)
    TransactionResponse transfer(@Valid @RequestBody TransferRequest request){
        return toResponse(transactionService.transfer(request.sourceAccountId(),request.destinationAccountId(),request.amount(),request.idempotencyKey()));
    }
    // A concurrent request with the same idempotency key can pass the lookup and hit the unique constraint.
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Void> duplicateRequest(){
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }
    @GetMapping
    List<TransactionResponse> list(){
        return transactions.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }
    private TransactionResponse toResponse(BankTransaction t){return new TransactionResponse(t.getId(),t.getSourceAccountId(),t.getDestinationAccountId(),t.getAmount(),t.getStatus());}
}
