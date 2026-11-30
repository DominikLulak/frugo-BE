package com.lulak.frugo.service.customer.CRUD;

import com.lulak.frugo.dto.customer.CRUD.CustomerContactCrudDto;
import com.lulak.frugo.dto.customer.CRUD.CustomerCreateDto;
import com.lulak.frugo.model.Country;
import com.lulak.frugo.model.customer.Customer;
import com.lulak.frugo.model.customer.CustomerContact;
import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.repository.customer.CustomerContactRepository;
import com.lulak.frugo.repository.customer.CustomerRepository;
import com.lulak.frugo.repository.order.OrderRepository;
import com.lulak.frugo.repository.referenceData.CountryRepository;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import com.lulak.frugo.service.event.EventLogTrackingService;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class CustomerCrudService {

    private static final String CREATE_EVENT_CODE = "CUSTOMER_CREATED";
    private static final String UPDATE_EVENT_CODE = "CUSTOMER_UPDATED";
    private static final String CREATE_CONTACT_EVENT_CODE = "CUSTOMER_CONTACT_CREATED";
    private static final String UPDATE_CONTACT_EVENT_CODE = "CUSTOMER_CONTACT_UPDATED";
    private static final String DELETE_CONTACT_EVENT_CODE = "CUSTOMER_CONTACT_DELETED";

    private final CountryRepository countryRepository;
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final CustomerContactRepository customerContactRepository;
    private final CurrentEmployeeService currentEmployeeService;
    private final EventLogTrackingService eventLogTrackingService;

    public CustomerCrudService(
            CountryRepository countryRepository,
            CustomerRepository customerRepository,
            OrderRepository orderRepository,
            CustomerContactRepository customerContactRepository,
            CurrentEmployeeService currentEmployeeService, EventLogTrackingService eventLogTrackingService){
        this.countryRepository = countryRepository;
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
        this.customerContactRepository = customerContactRepository;
        this.currentEmployeeService = currentEmployeeService;
        this.eventLogTrackingService = eventLogTrackingService;
    }

    @Transactional
    public Customer createCustomer(
            CustomerCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_EVENT_CODE,
                actingEmployee,
                null,
                "Create customer",
                Map.of(
                        "name", dto.getName(),
                        "companyId", dto.getCompanyId(),
                        "city", dto.getCity(),
                        "registered", dto.isRegistered()
                )
        );

        try{
            Customer customer = eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_CUSTOMER",
                    "Create customer record",
                    Map.of(
                            "name", dto.getName(),
                            "companyId", dto.getCompanyId(),
                            "city", dto.getCity(),
                            "registered", dto.isRegistered()
                    ),
                    "CUSTOMER_CREATE_FAILED",
                    () -> {
                        Country country = countryRepository.findById(dto.getCountryId())
                                .orElseThrow(() -> new RuntimeException("Country not found: " + dto.getCountryId()));

                        Customer newCustomer = new Customer();

                        applyCustomerData(newCustomer, dto, country);

                        newCustomer = customerRepository.save(newCustomer);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "CUSTOMER",
                                newCustomer.getId()
                        );

                        return newCustomer;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return customer;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public Customer updateCustomer(
            Integer customerId,
            CustomerCreateDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_EVENT_CODE,
                actingEmployee,
                String.valueOf(customerId),
                "UPDATE_CUSTOMER",
                Map.of(
                        "customerId", customerId,
                        "name", dto.getName(),
                        "companyId", dto.getCompanyId(),
                        "city", dto.getCity(),
                        "registered", dto.isRegistered()
                )
        );

        try{
            Customer customer = eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_CUSTOMER",
                    "Update customer record",
                    Map.of(
                            "customerId", customerId,
                            "name", dto.getName(),
                            "companyId", dto.getCompanyId(),
                            "city", dto.getCity(),
                            "registered", dto.isRegistered()
                    ),
                    "CUSTOMER_UPDATE_FAILED",
                    () -> {
                        Country country = countryRepository.findById(dto.getCountryId())
                                .orElseThrow(() -> new RuntimeException("Country not found: " + dto.getCountryId()));

                        Customer existinCustomer = customerRepository.findById(customerId)
                                .orElseThrow(() -> new RuntimeException("Customer not found " + customerId));

                        applyCustomerData(existinCustomer, dto, country);

                        existinCustomer = customerRepository.save(existinCustomer);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "CUSTOMER",
                                existinCustomer.getId()
                        );

                        return existinCustomer;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
            return customer;
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    //Do we really need this?
    @Transactional
    public void deleteCustomer(Integer customerId){
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new RuntimeException("Customer not found!"));

        boolean isUsed = orderRepository.existsByCustomerId(customerId);

        if(isUsed){
            throw new RuntimeException("Customer cannot be deleted because it is used by a order!");
        }

        customerRepository.delete(customer);
    }

    @Transactional
    public void addCustomerContact(
            Integer customerId,
            CustomerContactCrudDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                CREATE_CONTACT_EVENT_CODE,
                actingEmployee,
                String.valueOf(customerId),
                "Add customer contact",
                Map.of("customerId", customerId)
        );

        try{
            eventLogTrackingService.executeStep(
                    eventLogId,
                    "CREATE_CUSTOMER_CONTACT",
                    "Add new customer contact for customer",
                    Map.of("customerId", customerId),
                    "CREATE_CUSTOMER_CONTACT_FAILED",
                    () -> {
                        Customer customer = customerRepository.findById(customerId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Customer not found " + customerId
                                ));

                        CustomerContact newContact = new CustomerContact();

                        applyCustomerContactData(customer, newContact, dto);

                        newContact = customerContactRepository.save(newContact);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "CUSTOMER_CONTACT",
                                newContact.getId()
                        );

                        return newContact;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public void updateCustomerContact(
            Integer customerId,
            Integer customerContactId,
            CustomerContactCrudDto dto
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                UPDATE_CONTACT_EVENT_CODE,
                actingEmployee,
                String.valueOf(customerContactId),
                "Update customer contact",
                Map.of(
                        "customerId", customerId,
                        "customerContactId", customerContactId,
                        "primary", dto.isPrimary()
                )
        );

        try{
            eventLogTrackingService.executeStep(
                    eventLogId,
                    "UPDATE_CUSTOMER_CONTACT",
                    "Update customer contact",
                    Map.of(
                            "customerId", customerId,
                            "customerContactId", customerContactId,
                            "primary", dto.isPrimary()
                    ),
                    "UPDATE_CUSTOMER_CONTACT_FAILED",
                    () -> {
                        Customer customer = customerRepository.findById(customerId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Customer not found " + customerId
                                ));
                        CustomerContact existingContact = customerContactRepository.findById(customerContactId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Customer contact not found " + customerContactId
                                ));

                        if(!existingContact.getCustomer().getId().equals(customerId)){
                            throw new IllegalArgumentException(
                                    "Customer contact does not belong to customer " + customerId
                            );
                        }

                        applyCustomerContactData(customer, existingContact, dto);

                        existingContact = customerContactRepository.save(existingContact);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "CUSTOMER_CONTACT",
                                existingContact.getId()
                        );

                        return existingContact;
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    @Transactional
    public void deleteCustomerContact(
            Integer customerId,
            Integer customerContactId
    ){
        Employee actingEmployee = currentEmployeeService.getCurrentEmployee();

        Long eventLogId = eventLogTrackingService.startEvent(
                DELETE_CONTACT_EVENT_CODE,
                actingEmployee,
                String.valueOf(customerContactId),
                "Delete customer contact",
                Map.of(
                        "customerId", customerId,
                        "customerContactId", customerContactId
                )
        );

        try{
            eventLogTrackingService.executeVoidStep(
                    eventLogId,
                    "DELETE_CUSTOMER_CONTACT",
                    "Delete customer contact",
                    Map.of(
                            "customerId", customerId,
                            "customerContactId", customerContactId
                    ),
                    "DELETE_CUSTOMER_CONTACT_FAILED",
                    () -> {
                        CustomerContact customerContact = customerContactRepository.findById(customerContactId)
                                .orElseThrow(() -> new RuntimeException(
                                        "Customer contact not found " + customerContactId
                                ));

                        if(!customerContact.getCustomer().getId().equals(customerId)){
                            throw new IllegalArgumentException(
                                    "Customer contact does not belong to customer " + customerId
                            );
                        }

                        customerContactRepository.delete(customerContact);

                        eventLogTrackingService.addEntity(
                                eventLogId,
                                "CUSTOMER_CONTACT",
                                customerContactId
                        );
                    }
            );

            eventLogTrackingService.completeEvent(eventLogId);
        }catch (RuntimeException e){
            eventLogTrackingService.failEvent(eventLogId);
            throw e;
        }
    }

    private void applyCustomerData(
            Customer customer,
            CustomerCreateDto dto,
            Country country
    ){
        customer.setName(dto.getName());
        customer.setCompanyId(dto.getCompanyId());
        customer.setCountry(country);
        customer.setCity(dto.getCity());
        customer.setPostalCode(dto.getPostalCode());
        customer.setStreet(dto.getStreet());
        customer.setHouseNumber(dto.getHouseNumber());
        customer.setRegistered(dto.isRegistered());
    }

    private void applyCustomerContactData(
            Customer customer,
            CustomerContact customerContact,
            CustomerContactCrudDto dto
    ){
        customerContact.setCustomer(customer);
        customerContact.setName(dto.getName());
        customerContact.setPhoneNumber(dto.getPhoneNumber());
        customerContact.setEmail(dto.getEmail());
        customerContact.setPrimary(dto.isPrimary());
    }
}
