package com.lulak.frugo.service.auth;

import com.lulak.frugo.dto.employee.ChangePasswordRequest;
import com.lulak.frugo.model.employee.EmployeeLogin;
import com.lulak.frugo.service.employee.CurrentEmployeeService;
import jakarta.transaction.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class ChangePasswordService {

    private final CurrentEmployeeService currentEmployeeService;
    private final PasswordEncoder passwordEncoder;

    public ChangePasswordService(
            CurrentEmployeeService currentEmployeeService,
            PasswordEncoder passwordEncoder
    ) {
        this.currentEmployeeService = currentEmployeeService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void changePassword(ChangePasswordRequest request){
        if(request == null){
            throw new IllegalArgumentException("Request must not be null");
        }

        String currentPassword = request.getCurrentPassword();
        String newPassword = request.getNewPassword();
        String confirmPassword = request.getConfirmPassword();

        if(isBlank(currentPassword)
                || isBlank(newPassword)
                || isBlank(confirmPassword)
        ){
            throw new IllegalArgumentException("All password field are required");
        }

        if(!newPassword.equals(confirmPassword)){
            throw new IllegalArgumentException("New password confirmation does not match");
        }

        EmployeeLogin login = currentEmployeeService.getCurrentLogin();

        if(!passwordEncoder.matches(
                currentPassword,
                login.getPasswordHash()
        )){
            throw new IllegalArgumentException("Current password is incorrect");
        }

        if(passwordEncoder.matches(
                newPassword,
                login.getPasswordHash()
        )){
            throw new IllegalArgumentException(
                    "New password must be different from the current password"
            );
        }

        login.setPasswordHash(passwordEncoder.encode(newPassword));
    }

    private boolean isBlank(String value){
        return value == null || value.isBlank();
    }
}
