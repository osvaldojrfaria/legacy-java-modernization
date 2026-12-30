package io.github.osvaldojrfaria.billing.service;

import io.github.osvaldojrfaria.billing.dto.CustomerDTO;
import io.github.osvaldojrfaria.billing.model.Customer;
import io.github.osvaldojrfaria.billing.repository.CustomerRepository;
import java.util.ArrayList;
import java.util.List;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class CustomerService {

    @Autowired
    private CustomerRepository customerRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @SuppressWarnings("unchecked")
    public List<CustomerDTO> search(String name) {
        String sql = "select * from customer";
        if (name != null && !name.isEmpty()) {
            sql += " where lower(name) like '%" + name.toLowerCase() + "%'";
        }
        List<Customer> customers = entityManager.createNativeQuery(sql + " order by id", Customer.class).getResultList();
        List<CustomerDTO> result = new ArrayList<CustomerDTO>();
        for (Customer customer : customers) {
            result.add(toDTO(customer));
        }
        return result;
    }

    public CustomerDTO find(Long id) {
        return toDTO(load(id));
    }

    public CustomerDTO create(CustomerDTO dto) {
        Customer customer = new Customer();
        customer.setName(dto.getName());
        customer.setEmail(dto.getEmail());
        customer.setCountry(dto.getCountry());
        return toDTO(customerRepository.save(customer));
    }

    Customer load(Long id) {
        Customer customer = customerRepository.findById(id).orElse(null);
        if (customer == null) {
            throw new NotFoundException("Customer not found: " + id);
        }
        return customer;
    }

    private CustomerDTO toDTO(Customer customer) {
        CustomerDTO dto = new CustomerDTO();
        dto.setId(customer.getId());
        dto.setName(customer.getName());
        dto.setEmail(customer.getEmail());
        dto.setCountry(customer.getCountry());
        return dto;
    }
}
