package com.secura.dnft.entity;

import java.time.LocalDateTime;
import java.util.List;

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
@Table(name = "secura_worklist_config")
@IdClass(SecuraWorkListConfigId.class)
public class SecuraWorkListConfig {
    @Id
    @Column(name = "apartment_id", nullable = false)
    private String apartmentId;

    @Id
    @Column(name = "worklist_type", nullable = false)
    private String worklistType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "assigned_profiles_list", columnDefinition = "jsonb")
    private List<Object> assignedProfilesList;

    @Column(name = "description")
    private String description;

    @UpdateTimestamp
    @Column(name = "lst_updt_ts")
    private LocalDateTime lastUpdatedAt;

    @Column(name = "lst_updt_usr")
    private String lastUpdatedBy;
}
