package com.cpd.hotewl_system.auth_service_api.service.impl;

import com.cpd.hotewl_system.auth_service_api.config.KeycloakSecurityUtil;
import com.cpd.hotewl_system.auth_service_api.dto.request.LoginRequestDto;
import com.cpd.hotewl_system.auth_service_api.dto.request.PasswordRequestDto;
import com.cpd.hotewl_system.auth_service_api.dto.request.SystemUserRequestDto;
import com.cpd.hotewl_system.auth_service_api.entity.Otp;
import com.cpd.hotewl_system.auth_service_api.entity.SystemUser;
import com.cpd.hotewl_system.auth_service_api.exceptions.BadRequestException;
import com.cpd.hotewl_system.auth_service_api.exceptions.DuplicateEntryException;
import com.cpd.hotewl_system.auth_service_api.exceptions.EntryNotFoundException;
import com.cpd.hotewl_system.auth_service_api.exceptions.UnAuthorizedException;
import com.cpd.hotewl_system.auth_service_api.repo.OtpRepo;
import com.cpd.hotewl_system.auth_service_api.repo.SystemUserRepo;
import com.cpd.hotewl_system.auth_service_api.service.EmailService;
import com.cpd.hotewl_system.auth_service_api.service.SystemUserService;
import com.cpd.hotewl_system.auth_service_api.util.OtpGenerator;


import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.common.util.MultivaluedHashMap;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SystemUserServiceImpl implements SystemUserService {
    @Value("${keycloak.config.realm}")
    private String realm;

    private final SystemUserRepo systemUserRepo;
    private final OtpRepo otpRepo;
    private final KeycloakSecurityUtil keycloakSecurityUtil;
    private final OtpGenerator otpGenerator;
    private final EmailService emailService;

    private UserRepresentation mapUserRepo(SystemUserRequestDto dto, boolean isEmailVerified, boolean isEnabled) {
        UserRepresentation user = new UserRepresentation();
        user.setEmail(dto.getEmail());
        user.setFirstName(dto.getFirstName());
        user.setLastName(dto.getEmail());
        user.setEnabled(isEnabled);
        user.setEmailVerified(isEmailVerified);
        List<CredentialRepresentation> credList = new ArrayList<>();
        CredentialRepresentation cred = new CredentialRepresentation();
        cred.setTemporary(false);
        cred.setValue(dto.getPassword());
        credList.add(cred);
        user.setCredentials(credList);
        return user;
    }

    @Override
    public void createUser(SystemUserRequestDto dto) {
        if (dto.getFirstName() == null || dto.getFirstName().trim().isEmpty()) {
            throw new BadRequestException("First name is required");
        }

        if (dto.getLastName() == null || dto.getLastName().trim().isEmpty()) {
            throw new BadRequestException("last name is required");
        }

        if (dto.getEmail() == null || dto.getEmail().trim().isEmpty()) {
            throw new BadRequestException("last name is required");
        }


        String userId = "";
        String otp = "";
        Keycloak keycloak = null;

        UserRepresentation existingUser = null;
        keycloak = keycloakSecurityUtil.getKeycloakInstance();

        existingUser = keycloak.realm(realm).users().search(dto.getEmail()).stream()
                .findFirst().orElse(null);

        if (existingUser != null) {
            Optional<SystemUser> selectedSystemUserFromAuthService =
                    systemUserRepo.findByEmail(dto.getEmail());
            if (selectedSystemUserFromAuthService.isEmpty()) {
                keycloak.realm(realm).users().delete(existingUser.getId());
            } else {
                throw new DuplicateEntryException("Email already exists");
            }

        } else {
            Optional<SystemUser> selectedSystemUserFromAuthService = systemUserRepo.findByEmail(dto.getEmail());
            if (selectedSystemUserFromAuthService.isPresent()) {
                Optional<Otp> selectedOtp = otpRepo.findBySystemUserUserId(selectedSystemUserFromAuthService.get().getUserId());
                if (selectedOtp.isPresent()) {
                    otpRepo.deleteById(selectedOtp.get().getPropertyId());
                }
                systemUserRepo.deleteById(selectedSystemUserFromAuthService.get().getUserId());
            }

        }
        UserRepresentation userRepresentation = mapUserRepo(dto, false, false);
        Response response = keycloak.realm(realm).users().create(userRepresentation);
        if (response.getStatus() == Response.Status.CREATED.getStatusCode()) {
            RoleRepresentation roleRepresentation = keycloak.realm(realm).roles().get("user").toRepresentation();
            userId = response.getLocation().getPath().replaceAll(".*/([^/]+)$", "$1");
            keycloak.realm(realm).users().get(userId).roles().realmLevel().add(Arrays.asList(roleRepresentation));
            UserRepresentation createdUser = keycloak.realm(realm).users().get(userId).toRepresentation();

            SystemUser sUser = SystemUser.builder()
                    .userId(userId)
                    .keycloakId(createdUser.getId())
                    .firstname(dto.getFirstName())
                    .lastName(dto.getLastName())
                    .email(dto.getEmail())
                    .contact(dto.getContact())
                    .isActive(false)
                    .isAccountNonExpired(true)
                    .isAccountNonLocked(true)
                    .isEnabled(false)
                    .isEmailVerified(false)
                    .createdAt(new Date().toInstant())
                    .updatedAt(new Date().toInstant())
                    .build();


            SystemUser savedUser = systemUserRepo.save(sUser);
            Otp createdOtp = Otp.builder()
                    .propertyId(UUID.randomUUID().toString())
                    .OTP(otpGenerator.generateOtp(5))
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .isVerified(false)
                    .attempts(0)
                    .build();
            otpRepo.save(createdOtp);
            emailService.sendUserSignUpVerificationCode(dto.getEmail(), "Verifying your Email", createdOtp.getOTP(), dto.getFirstName());

        }
    }
    @Override
    public void initializeHosts(List<SystemUserRequestDto> users) throws IOException {
        for (SystemUserRequestDto dto : users) {
            Optional<SystemUser> selectedUser = systemUserRepo.findByEmail(dto.getEmail());
            if (selectedUser.isPresent()) {
                continue;
            }
            String userId = "";
            String otp = "";
            Keycloak keycloak = null;

            UserRepresentation existingUser = null;
            keycloak = keycloakSecurityUtil.getKeycloakInstance();

            existingUser = keycloak.realm(realm).users().search(dto.getEmail()).stream()
                    .findFirst().orElse(null);

            if (existingUser != null) {
                Optional<SystemUser> selectedSystemUserFromAuthService =
                        systemUserRepo.findByEmail(dto.getEmail());
                if (selectedSystemUserFromAuthService.isEmpty()) {
                    keycloak.realm(realm).users().delete(existingUser.getId());
                } else {
                    throw new DuplicateEntryException("Email already exists");
                }

            } else {
                Optional<SystemUser> selectedSystemUserFromAuthService = systemUserRepo.findByEmail(dto.getEmail());
                if (selectedSystemUserFromAuthService.isPresent()) {
                    Optional<Otp> selectedOtp = otpRepo.findBySystemUserUserId(selectedSystemUserFromAuthService.get().getUserId());
                    if (selectedOtp.isPresent()) {
                        otpRepo.deleteById(selectedOtp.get().getPropertyId());
                    }
                    systemUserRepo.deleteById(selectedSystemUserFromAuthService.get().getUserId());
                }

            }
            UserRepresentation userRepresentation = mapUserRepo(dto, true, true);
            Response response = keycloak.realm(realm).users().create(userRepresentation);
            if (response.getStatus() == Response.Status.CREATED.getStatusCode()) {
                RoleRepresentation roleRepresentation = keycloak.realm(realm).roles().get("host").toRepresentation();
                userId = response.getLocation().getPath().replaceAll(".*/([^/]+)$", "$1");
                keycloak.realm(realm).users().get(userId).roles().realmLevel().add(Arrays.asList(roleRepresentation));
                UserRepresentation createdUser = keycloak.realm(realm).users().get(userId).toRepresentation();

                SystemUser sUser = SystemUser.builder()
                        .userId(userId)
                        .keycloakId(createdUser.getId())
                        .firstname(dto.getFirstName())
                        .lastName(dto.getLastName())
                        .email(dto.getEmail())
                        .contact(dto.getContact())
                        .isActive(true)
                        .isAccountNonExpired(true)
                        .isAccountNonLocked(true)
                        .isEnabled(true)
                        .isEmailVerified(true)
                        .createdAt(new Date().toInstant())
                        .updatedAt(new Date().toInstant())
                        .build();


                SystemUser savedUser = systemUserRepo.save(sUser);
                Otp createdOtp = Otp.builder()
                        .propertyId(UUID.randomUUID().toString())
                        .OTP(otpGenerator.generateOtp(5))
                        .createdAt(Instant.now())
                        .updatedAt(Instant.now())
                        .isVerified(false)
                        .attempts(0)
                        .build();
                otpRepo.save(createdOtp);
                emailService.sendHostPassword(dto.getEmail(), "Access system Using this password", dto.getPassword(), dto.getFirstName());

            }
        }

    }
    @Override
    public void resend(String email, String type) {
        try {
            Optional<SystemUser> selectedUser = systemUserRepo.findByEmail(email);
            if (selectedUser.isEmpty()) {
                throw new EntryNotFoundException("unable to find any users associated with the provided email address");
            }
            SystemUser systemUser = selectedUser.get();
            if (type.equalsIgnoreCase("SIGNUP")) {
                if (systemUser.isEmailVerified()) {
                    throw new DuplicateEntryException("the email is already activated");
                }
            }
            Otp selectedOtpObj = systemUser.getOtp();
            if (selectedOtpObj.getAttempts() >= 3) {
                String code = otpGenerator.generateOtp(5);

                selectedOtpObj.setAttempts(0);
                selectedOtpObj.setOTP(code);
                selectedOtpObj.setIsVerified(false);
                selectedOtpObj.setUpdatedAt(new Date().toInstant());
                otpRepo.save(selectedOtpObj);

                emailService.sendUserSignUpVerificationCode(systemUser.getEmail(), "verify your email",
                        code, systemUser.getFirstname());
            }

        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }
    @Override
    public void forgotPasswordSendVerification(String email) {
        try {
            Optional<SystemUser> selectedUser = systemUserRepo.findByEmail(email);
            if (selectedUser.isEmpty()) {
                throw new EntryNotFoundException("unable to find any users associated with the provided email address");
            }
            SystemUser systemUser = selectedUser.get();

            Keycloak keycloak = null;
            keycloak = keycloakSecurityUtil.getKeycloakInstance();
            UserRepresentation existingUser = keycloak.realm(realm).users().search(email).stream().findFirst().orElse(null);

            if (existingUser == null) {
                throw new EntryNotFoundException("unable to find any users associated with the provided email address");
            }
            Otp selectedOtpObj = systemUser.getOtp();

            if (selectedOtpObj.getAttempts() >= 3) {

                String code = otpGenerator.generateOtp(5);

                selectedOtpObj.setAttempts(0);
                selectedOtpObj.setOTP(code);
                selectedOtpObj.setIsVerified(false);
                selectedOtpObj.setUpdatedAt(new Date().toInstant());
                otpRepo.save(selectedOtpObj);

                emailService.sendUserSignUpVerificationCode(systemUser.getEmail(),
                        "verify your email to reset the password", code, systemUser.getFirstname());
            }

        } catch (Exception e) {
            throw new RuntimeException(e.getMessage());
        }
    }
    @Override
    public boolean verifyReset(String otp, String email) {
        try {
            Optional<SystemUser> selectedUser = systemUserRepo.findByEmail(email);
            if (selectedUser.isEmpty()) {
                throw new EntryNotFoundException("unable to find any users associated with the provided email address");
            }
            SystemUser systemUser = selectedUser.get();
            Otp otpOb = systemUser.getOtp();

            if (otpOb.getOTP().equals(otp)) {
                //otpRepo.deleteById(otpOb.getPropertyId());
                otpOb.setAttempts(otpOb.getAttempts() + 1);
                otpOb.setUpdatedAt(new Date().toInstant());
                otpOb.setIsVerified(true);
                otpRepo.save(otpOb);
                return true;
            } else {
                if (otpOb.getAttempts() >= 5) {
                    resend(email, "Password");
                    throw new BadRequestException("you have a new verification code");
                }
                otpOb.setAttempts(otpOb.getAttempts() + 1);
                otpOb.setUpdatedAt(new Date().toInstant());
                otpRepo.save(otpOb);
                return false;
            }

        } catch (RuntimeException e) {

            throw new RuntimeException(e.getMessage());

        }


    }
    @Override
    public boolean passwordReset(PasswordRequestDto dto) {
        try {
            Optional<SystemUser> selectedUserObj = systemUserRepo.findByEmail(dto.getEmail());
            if (selectedUserObj.isPresent()) {
                throw new EntryNotFoundException("unable to find any users associated with the provided email address");
            }
            SystemUser systemUser = selectedUserObj.get();
            Otp otp = systemUser.getOtp();
            Keycloak keycloak = keycloakSecurityUtil.getKeycloakInstance();
            List<UserRepresentation> keycloakUsers = keycloak.realm(realm).users().search(systemUser.getEmail());
            if (!keycloakUsers.isEmpty() && otp.getOTP().equals(dto.getCode())) {
                UserRepresentation keycloakUser = keycloakUsers.get(0);
                UserResource userResource = keycloak.realm(realm).users().get(keycloakUser.getId());
                CredentialRepresentation newPassword = new CredentialRepresentation();
                newPassword.setType(CredentialRepresentation.PASSWORD);
                newPassword.setValue(dto.getPassword());
                newPassword.setTemporary(false);
                userResource.resetPassword(newPassword);

                systemUser.setUpdatedAt(new Date().toInstant());
                systemUserRepo.save(systemUser);
                return true;
            }
            throw new BadRequestException("try again");
        } catch (Exception e) {
            throw new EntryNotFoundException("unable to find!");
        }
    }
    @Override
    public boolean verifyEmail(String otp, String email) {
        try {
            Optional<SystemUser> selectedUserObj = systemUserRepo.findByEmail(email);
            if (selectedUserObj.isEmpty()) {
                throw new EntryNotFoundException("unable to find any users associated with the provided email address");
            }
            SystemUser systemUser = selectedUserObj.get();
            Otp otpObj = systemUser.getOtp();
            if (otpObj.getIsVerified()) {
                throw new BadRequestException("this otp has been used");
            }
            if (otpObj.getAttempts() >= 5) {
                resend(email, "SIGNUP");
                return false;
            }
            if (otpObj.getOTP().equals(otp)) {
                UserRepresentation keycloakUser = keycloakSecurityUtil
                        .getKeycloakInstance()
                        .realm(realm)
                        .users()
                        .search(email)
                        .stream()
                        .findFirst()
                        .orElseThrow(() -> new EntryNotFoundException("user not Found"));
                keycloakUser.setEmailVerified(true);
                keycloakUser.setEnabled(true);

                keycloakSecurityUtil.getKeycloakInstance().realm(realm)
                        .users().get(keycloakUser.getId()).update(keycloakUser);

                systemUser.setEmailVerified(true);
                systemUser.setEnabled(true);
                systemUser.setActive(true);

                systemUserRepo.save(systemUser);
                otpObj.setIsVerified(true);
                otpObj.setAttempts(otpObj.getAttempts() + 1);
                otpRepo.save(otpObj);
                return true;
            } else {
                if (otpObj.getAttempts() >= 5) {
                    resend(email, "SIGNUP");
                    return false;
                }
                otpObj.setAttempts(otpObj.getAttempts() + 1);
                otpRepo.save(otpObj);
            }
            return false;
        } catch (Exception ex) {
            throw new EntryNotFoundException("unable to find!");
        }
    }
    @Override
    public Object userLogin(LoginRequestDto dto) {
        try {
            Optional<SystemUser> selectedUserObj = systemUserRepo.findByEmail(dto.getEmail());
            if (selectedUserObj.isPresent()) {
                throw new EntryNotFoundException("unable to find any users associated with the provided email address");
            }
            SystemUser systemUser = selectedUserObj.get();
            if (!systemUser.isEmailVerified()) {
                resend(dto.getEmail(), "SIGNUP");
                throw new UnAuthorizedException("please verify email");
            }
            MultivaluedHashMap<String, String> requestBody = new MultivaluedHashMap<>();
            requestBody.add("client_id", "");
            requestBody.add("grant_type", OAuth2Constants.PASSWORD);
            requestBody.add("username", dto.getEmail());
            requestBody.add("client_secret", "");
            requestBody.add("password", dto.getPassword());
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<Object> response = restTemplate.postForEntity("KeycloakAPiURl", requestBody, Object.class);
            return response.getBody();
        } catch (Exception e) {
            throw new EntryNotFoundException("unable to find!");
        }
    }


}
