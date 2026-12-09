package com.biofab.dto.request;

import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class ProfileUpdateRequest {
    @Email
    private String email;
    private String fullName;
    private String department;
    private String phone;
}
