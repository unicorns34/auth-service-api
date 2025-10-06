package com.cpd.hotewl_system.auth_service_api;

import com.cpd.hotewl_system.auth_service_api.dto.request.SystemUserRequestDto;
import com.cpd.hotewl_system.auth_service_api.service.SystemUserService;
import com.cpd.hotewl_system.auth_service_api.util.PasswordGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

import java.util.Arrays;

@SpringBootApplication
@EnableDiscoveryClient
@RequiredArgsConstructor
public class AuthServiceApiApplication implements CommandLineRunner {

    private final SystemUserService systemUserService;

    private final PasswordGenerator generator;

    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApiApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {

        SystemUserRequestDto user_1 = new SystemUserRequestDto("ABC", "XYZ", "abc@gmail.com", generator.generatePassword(), "0770054047");
        SystemUserRequestDto user_2 = new SystemUserRequestDto("DEF", "XYZ", "def@gmail.com", generator.generatePassword(), "0770054048");
        systemUserService.initializeHosts(Arrays.asList(user_1, user_2));
    }
}
