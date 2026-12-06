package com.lulak.frugo.service.employee;

import com.lulak.frugo.model.employee.Employee;
import com.lulak.frugo.model.employee.EmployeeLogin;
import com.lulak.frugo.repository.employee.EmployeeLoginRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentEmployeeService {

    private final EmployeeLoginRepository employeeLoginRepository;

    public CurrentEmployeeService(
            EmployeeLoginRepository employeeLoginRepository
    ){
        this.employeeLoginRepository = employeeLoginRepository;
    }

    public String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if(authentication == null || !authentication.isAuthenticated()){
            throw new IllegalStateException("User is not authenticated");
        }
        return authentication.getName();
    }

    public EmployeeLogin getCurrentLogin(){
        String username = getCurrentUsername();

        return employeeLoginRepository
                .findByUsername(username)
                .orElseThrow(() -> new IllegalStateException(
                        "Employee login not found: " + username
                ));
    }

    public Employee getCurrentEmployee(){
        return getCurrentLogin().getEmployee();
    }

    public Integer getCurrentEmployeeId(){
        return getCurrentLogin().getEmployeeId();
    }
}
