package com.cpd.hotewl_system.auth_service_api.service;

import com.cpd.hotewl_system.auth_service_api.dto.request.LoginRequestDto;
import com.cpd.hotewl_system.auth_service_api.dto.request.PasswordRequestDto;
import com.cpd.hotewl_system.auth_service_api.dto.request.SystemUserRequestDto;

import java.io.IOException;
import java.util.List;

public interface SystemUserService {
    public void createUser(SystemUserRequestDto dto);

    public void initializeHosts(List<SystemUserRequestDto> users) throws IOException;

    public void resend(String email, String type);

    public void forgotPasswordSendVerification(String email);

    public boolean verifyReset(String otp, String email);

    public boolean passwordReset(PasswordRequestDto dto);

    public boolean verifyEmail(String otp, String email);

    public Object userLogin(LoginRequestDto dto);
}
