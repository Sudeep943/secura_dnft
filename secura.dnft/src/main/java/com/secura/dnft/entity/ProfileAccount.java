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
@Table(name = "secura_profile_account")
@IdClass(ProfileAccountId.class)
public class ProfileAccount {
    @Id
    @Column(name = "profile_id", nullable = false)
    private String profileId;

    @Id
    @Column(name = "apartment_id", nullable = false)
    private String apartmentId;

    @Column(name = "position")
    private String position;

    @Column(name = "role")
    private String role;

    @Column(name = "jobeposition")
    private String jobeposition;

    @Column(name = "flat_id")
    private String flatId;

    @Column(name = "status")
    private String status;

    @CreationTimestamp
    @Column(name = "created_on", updatable = false)
    private LocalDateTime createdOn;

    @Column(name = "create_by", updatable = false)
    private String createBy;

    @Column(name = "last_updt_by")
    private String lastUpdtBy;

    @UpdateTimestamp
    @Column(name = "lst_updt_on")
    private LocalDateTime lstUpdtOn;

	public String getProfileId() {
		return profileId;
	}

	public void setProfileId(String profileId) {
		this.profileId = profileId;
	}

	public String getApartmentId() {
		return apartmentId;
	}

	public void setApartmentId(String apartmentId) {
		this.apartmentId = apartmentId;
	}

	public String getPosition() {
		return position;
	}

	public void setPosition(String position) {
		this.position = position;
	}

	public String getRole() {
		return role;
	}

	public void setRole(String role) {
		this.role = role;
	}

	public String getJobeposition() {
		return jobeposition;
	}

	public void setJobeposition(String jobeposition) {
		this.jobeposition = jobeposition;
	}

	public String getFlatId() {
		return flatId;
	}

	public void setFlatId(String flatId) {
		this.flatId = flatId;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public LocalDateTime getCreatedOn() {
		return createdOn;
	}

	public void setCreatedOn(LocalDateTime createdOn) {
		this.createdOn = createdOn;
	}

	public String getCreateBy() {
		return createBy;
	}

	public void setCreateBy(String createBy) {
		this.createBy = createBy;
	}

	public String getLastUpdtBy() {
		return lastUpdtBy;
	}

	public void setLastUpdtBy(String lastUpdtBy) {
		this.lastUpdtBy = lastUpdtBy;
	}

	public LocalDateTime getLstUpdtOn() {
		return lstUpdtOn;
	}

	public void setLstUpdtOn(LocalDateTime lstUpdtOn) {
		this.lstUpdtOn = lstUpdtOn;
	}
    
    
    
    
}
