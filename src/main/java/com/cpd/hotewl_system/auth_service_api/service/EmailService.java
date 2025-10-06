package com.cpd.hotewl_system.auth_service_api.service;

import java.io.IOException;

public interface EmailService {

    boolean sendUserSignUpVerificationCode(String toEmail, String subject, String otp, String firstname);

    boolean sendHostPassword(String toEmail, String subject, String password, String firstname) throws IOException;
}
