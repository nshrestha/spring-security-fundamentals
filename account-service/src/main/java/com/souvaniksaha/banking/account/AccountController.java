package com.souvaniksaha.banking.account;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/accounts")
class AccountController {
    private final AccountRepository accounts;
    AccountController(AccountRepository accounts){this.accounts=accounts;}
    record CreateAccountRequest(UUID ownerId,@NotBlank String accountNumber){}
    record AccountResponse(UUID id,UUID ownerId,String accountNumber,BigDecimal balance,String status){}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    AccountResponse create(@Valid @RequestBody CreateAccountRequest request){
        Account account=accounts.save(new Account(request.ownerId(),request.accountNumber()));
        return toResponse(account);
    }
    @GetMapping
    List<AccountResponse> list(){
        return accounts.findAllByOrderByAccountNumberAsc().stream().map(this::toResponse).toList();
    }
    @GetMapping("/{id}") AccountResponse get(@PathVariable UUID id){
        return accounts.findById(id).map(this::toResponse).orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }
    private AccountResponse toResponse(Account a){return new AccountResponse(a.getId(),a.getOwnerId(),a.getAccountNumber(),a.getBalance(),a.getStatus());}
}
