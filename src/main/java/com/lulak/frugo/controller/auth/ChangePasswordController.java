package com.lulak.frugo.controller.auth;

import com.lulak.frugo.dto.employee.ChangePasswordRequest;
import com.lulak.frugo.service.auth.ChangePasswordService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
@CrossOrigin("*")
public class ChangePasswordController {

    private final ChangePasswordService changePasswordService;

    public ChangePasswordController(ChangePasswordService changePasswordService) {
        this.changePasswordService = changePasswordService;
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(
            @RequestBody ChangePasswordRequest request
    ){
        changePasswordService.changePassword(request);
        return ResponseEntity.noContent().build();
    }
}
