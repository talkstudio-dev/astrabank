package com.astrabank.paymentservice.client;

import com.astrabank.paymentservice.dto.AccountDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "account-service")
public interface AccountClient {
    @GetMapping("/accounts/{iban}")
    AccountDto getByIban(@PathVariable("iban") String iban);
}