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

@Entity
@Table(name = "secura_worklist_assigned")
@IdClass(SecuraWorkListAssignedId.class)
public class SecuraWorkListAssigned {
    @Id
    @Column(name = "apartment_id", nullable = false)
    private String apartmentId;

    @Id
    @Column(name = "worklist_id", nullable = false)
    private String worklistId;

    @Id
    @Column(name = "profile_id", nullable = false)
    private String profileId;

    @Column(name = "type")
    private String type;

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

	public String getApartmentId() {
		return apartmentId;
	}

	public void setApartmentId(String apartmentId) {
		this.apartmentId = apartmentId;
	}

	public String getWorklistId() {
		return worklistId;
	}

	public void setWorklistId(String worklistId) {
		this.worklistId = worklistId;
	}

	public String getProfileId() {
		return profileId;
	}

	public void setProfileId(String profileId) {
		this.profileId = profileId;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

	public String getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}

	public LocalDateTime getLastUpdatedAt() {
		return lastUpdatedAt;
	}

	public void setLastUpdatedAt(LocalDateTime lastUpdatedAt) {
		this.lastUpdatedAt = lastUpdatedAt;
	}

	public String getLastUpdatedBy() {
		return lastUpdatedBy;
	}

	public void setLastUpdatedBy(String lastUpdatedBy) {
		this.lastUpdatedBy = lastUpdatedBy;
	}
    
    
}
