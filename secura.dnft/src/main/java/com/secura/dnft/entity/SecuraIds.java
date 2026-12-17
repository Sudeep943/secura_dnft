package com.secura.dnft.entity;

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
@Table(name = "secura_ids")
@IdClass(SecuraIdsId.class)
public class SecuraIds {
    @Id
    @Column(name = "apartment_id", nullable = false)
    private String apartmentId;

    @Id
    @Column(name = "profile_id", nullable = false)
    private String profileId;

    @Column(name = "id_proof_type")
    private String idProofType;

    @Column(name = "id_proof_no")
    private String idProofNo;

    @Column(name = "id_doc", columnDefinition = "TEXT")
    private String idDoc;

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
