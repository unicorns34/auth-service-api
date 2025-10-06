package com.cpd.hotewl_system.auth_service_api.util;


import lombok.*;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StandardResponseDto {
    private int code;
    private String message;
    private Object data;
}
