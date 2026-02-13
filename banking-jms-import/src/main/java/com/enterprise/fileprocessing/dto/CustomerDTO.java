package com.enterprise.fileprocessing.dto;

import com.enterprise.fileprocessing.domain.Customer;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.opencsv.bean.CsvBindByName;
import com.opencsv.bean.CsvDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO for customer data import/export
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDTO {
    
    @CsvBindByName(column = "Customer ID")
    private String customerId;
    @CsvBindByName(column = "First Name")
    private String firstName;
    @CsvBindByName(column = "Last Name")
    private String lastName;
    @CsvBindByName(column = "Email")
    private String email;
    @CsvBindByName(column = "Phone Number")
    private String phoneNumber;
    @CsvBindByName(column = "Address")
    private String address;
    @CsvBindByName(column = "City")
    private String city;
    @CsvBindByName(column = "State")
    private String state;
    @CsvBindByName(column = "Zip Code")
    private String zipCode;
    @CsvBindByName(column = "Country")
    private String country;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    @CsvBindByName(column = "Date of Birth")
    @CsvDate("yyyy-MM-dd")
    private LocalDate dateOfBirth;
    
    @CsvBindByName(column = "Status")
    private String status;

    public static CustomerDTO fromEntity(Customer customer) {
        return CustomerDTO.builder()
                .customerId(customer.getCustomerId())
                .firstName(customer.getFirstName())
                .lastName(customer.getLastName())
                .email(customer.getEmail())
                .phoneNumber(customer.getPhoneNumber())
                .address(customer.getAddress())
                .city(customer.getCity())
                .state(customer.getState())
                .zipCode(customer.getZipCode())
                .country(customer.getCountry())
                .dateOfBirth(customer.getDateOfBirth())
                .status(customer.getStatus().name())
                .build();
    }

    public Customer toEntity() {
        return Customer.builder()
                .customerId(this.customerId)
                .firstName(this.firstName)
                .lastName(this.lastName)
                .email(this.email)
                .phoneNumber(this.phoneNumber)
                .address(this.address)
                .city(this.city)
                .state(this.state)
                .zipCode(this.zipCode)
                .country(this.country)
                .dateOfBirth(this.dateOfBirth)
                .status(this.status != null ? 
                    Customer.CustomerStatus.valueOf(this.status) : 
                    Customer.CustomerStatus.ACTIVE)
                .build();
    }
}
