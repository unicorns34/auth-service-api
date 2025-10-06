package com.cpd.hotewl_system.auth_service_api.dto.request;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PasswordRequestDto {
    private String email;
    private String password;
    private String code;
}
