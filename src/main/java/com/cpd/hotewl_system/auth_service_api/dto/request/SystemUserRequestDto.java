package com.cpd.hotewl_system.auth_service_api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;


@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder
public class SystemUserRequestDto {
    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "first name must not exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Second name is required")
    @Size(max = 100, message = "second name must not exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email format is not valid")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 6, message = "password must be at least 6 characters")
    private String password;

    private String contact;
}
