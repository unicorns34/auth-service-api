package com.cpd.hotewl_system.auth_service_api.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "otp")
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class Otp {
    @Id
    @Column(name = "property_id", nullable = false, length = 80)
    private String propertyId;

    @Column(name = "OTP", nullable = false, length = 80)
    private String OTP;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "is_verified")
    private Boolean isVerified;

    @Column(name = "attempts")
    private Integer attempts;

    @OneToOne
    @JoinColumn(name = "system_user_id")
    private SystemUser systemUser;

}
