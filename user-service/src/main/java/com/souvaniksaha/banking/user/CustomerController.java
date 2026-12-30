package com.souvaniksaha.banking.user;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
@RestController @RequestMapping("/api/v1/users")
class CustomerController {
    private final CustomerRepository customers;
    CustomerController(CustomerRepository customers){this.customers=customers;}
    record CreateCustomerRequest(@NotBlank String fullName,@Email @NotBlank String email,@NotBlank String phone){}
    record CustomerResponse(UUID id,String fullName,String email,String phone,String status){}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    CustomerResponse create(@Valid @RequestBody CreateCustomerRequest request){
        Customer customer=customers.save(new Customer(request.fullName(),request.email(),request.phone()));
        return toResponse(customer);
    }
    @GetMapping("/{id}") CustomerResponse get(@PathVariable UUID id){
        return customers.findById(id).map(this::toResponse).orElseThrow(() -> new IllegalArgumentException("Customer not found"));
    }
    private CustomerResponse toResponse(Customer c){return new CustomerResponse(c.getId(),c.getFullName(),c.getEmail(),c.getPhone(),c.getStatus());}
}
