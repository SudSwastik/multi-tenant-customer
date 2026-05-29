package com.sudarshan.multi_tenant_customer.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class DataSourceConfig {

    @Bean
    public DataSource dataSource() {

        Map<Object, Object> dataSources = new HashMap<>();

        DriverManagerDataSource customer1 = new DriverManagerDataSource();
        customer1.setDriverClassName("org.postgresql.Driver");
        customer1.setUrl("jdbc:postgresql://localhost:5432/customer1_db");
        customer1.setUsername("postgres");
        customer1.setPassword("postgres");

        DriverManagerDataSource customer2 = new DriverManagerDataSource();
        customer2.setDriverClassName("org.postgresql.Driver");
        customer2.setUrl("jdbc:postgresql://localhost:5432/customer2_db");
        customer2.setUsername("postgres");
        customer2.setPassword("postgres");

        dataSources.put("customer1", customer1);
        dataSources.put("customer2", customer2);

        MultiTenantDataSource routingDataSource = new MultiTenantDataSource();
        routingDataSource.setTargetDataSources(dataSources);
        routingDataSource.setDefaultTargetDataSource(customer1);

        return routingDataSource;
    }
}