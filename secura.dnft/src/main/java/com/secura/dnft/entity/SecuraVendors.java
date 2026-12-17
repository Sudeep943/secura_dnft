package com.secura.dnft.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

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
@Table(name = "secura_vendors")
@IdClass(SecuraVendorsId.class)
public class SecuraVendors {
    @Id
    @Column(name = "apartment_id", nullable = false)
    private String apartmentId;

    @Id
    @Column(name = "vendor_id", nullable = false)
    private String vendorId;

    @Column(name = "type")
    private String type;

    @Column(name = "subtype")
    private String subtype;

    @Column(name = "date_of_start")
    private LocalDate dateOfStart;

    @Column(name = "date_of_exit")
    private LocalDate dateOfExit;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "list_of_documents", columnDefinition = "jsonb")
    private List<Object> listOfDocuments;

    @Column(name = "vendor_name")
    private String vendorName;

    @Column(name = "vendor_phone_no")
    private String vendorPhoneNo;

    @Column(name = "vendor_email_id")
    private String vendorEmailId;

    @Column(name = "status")
    private String status;

    @Column(name = "verification_status")
    private Boolean verificationStatus;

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
