package com.sudarshan.multi_tenant_customer.customer.service;

import com.sudarshan.multi_tenant_customer.customer.model.Customer;
import com.sudarshan.multi_tenant_customer.customer.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public Customer save(Customer customer) {
        return repository.save(customer);
    }

    public List<Customer> getAll() {
        return repository.findAll();
    }
}
