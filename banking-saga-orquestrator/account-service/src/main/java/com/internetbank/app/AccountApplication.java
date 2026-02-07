package com.internetbank.app;

import com.internetbank.app.model.Account;
import com.internetbank.app.repository.AccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;

@SpringBootApplication
public class AccountApplication {

	public static void main(String[] args) {
		SpringApplication.run(AccountApplication.class, args);
	}

    // Initialize sample accounts
//    @Bean
//    CommandLineRunner initDatabase(AccountRepository repository) {
//        return args -> {
//            repository.save(new Account(null, "ACC123", new BigDecimal("1000.00"), "ACTIVE"));
//            repository.save(new Account(null, "ACC456", new BigDecimal("500.00"), "ACTIVE"));
//            repository.save(new Account(null, "ACC789", new BigDecimal("2500.00"), "ACTIVE"));
//            System.out.println("Sample accounts initialized!");
//        };
//    }

}
