package com.astrabank.accountservice.controller;

import com.astrabank.accountservice.domain.Account;
import com.astrabank.accountservice.service.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Account create(@RequestParam String iban, @RequestParam BigDecimal initialBalance) {
        return service.create(iban, initialBalance);
    }

    @GetMapping("/{iban}")
    public Account get(@PathVariable String iban) {
        return service.getByIban(iban);
    }
}
