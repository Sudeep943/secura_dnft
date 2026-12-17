package com.secura.dnft.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "secura_employees")
@IdClass(SecuraEmployeesId.class)
public class SecuraEmployees {
    @Id
    @Column(name = "apartment_id", nullable = false)
    private String apartmentId;

    @Id
    @Column(name = "profile_id", nullable = false)
    private String profileId;

    @Column(name = "vendor_id")
    private String vendorId;

    @Column(name = "date_of_joining")
    private LocalDate dateOfJoining;

    @Column(name = "designation")
    private String designation;

    @Column(name = "manager_profile_id")
    private String managerProfileId;

    @Column(name = "status")
    private String status;

    @Column(name = "verification_status")
    private Boolean verificationStatus;

    @Column(name = "documents", columnDefinition = "TEXT")
    private String documents;

    @CreationTimestamp
    @Column(name = "creat_ts", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "creat_usr", updatable = false)
    private String createdBy;

    @UpdateTimestamp
    @Column(name = "lst_updt_ts")
    private LocalDateTime lastUpdatedAt;

    @Column(name = "lst_updt_usr")
    private String lastUpdatedBy;
}
