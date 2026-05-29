package com.sudarshan.multi_tenant_customer.customer.repository;

import com.sudarshan.multi_tenant_customer.customer.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {
}