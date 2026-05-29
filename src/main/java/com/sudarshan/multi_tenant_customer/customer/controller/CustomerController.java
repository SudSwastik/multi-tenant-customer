package com.sudarshan.multi_tenant_customer.customer.controller;

import com.sudarshan.multi_tenant_customer.customer.model.Customer;
import com.sudarshan.multi_tenant_customer.customer.repository.CustomerRepository;
import com.sudarshan.multi_tenant_customer.customer.service.CustomerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    @PostMapping
    public Customer save(@RequestBody Customer customer) {
        return service.save(customer);
    }

    @GetMapping
    public List<Customer> getAll() {
        return service.getAll();
    }
}