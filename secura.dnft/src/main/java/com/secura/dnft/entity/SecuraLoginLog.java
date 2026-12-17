package com.secura.dnft.entity;

import java.time.Instant;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.google.auto.value.AutoValue.Builder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "secura_login_log")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@IdClass(SecuraLoginLogId.class)
public class SecuraLoginLog {

    @Id
    @Column(name = "profileid", nullable = false, length = 100)
    private String profileId;

    @Column(name = "session_id", length = 100)
    private String sessionId;

    @Id
    @Column(name = "device", length = 255)
    private String device;

    @Column(name = "location_ip", length = 50)
    private String locationIp;

    @CreationTimestamp
    @Column(name = "creat_ts", updatable = false)
    private LocalDateTime creatTs;

    @UpdateTimestamp
    @Column(name = "last_updt_ts")
    private LocalDateTime lastUpdtTs;

    @Column(name = "loginattempt")
    private Integer loginAttempt;

    @Column(name = "refresh_token", length = 512)
    private String refreshToken;

    @Column(name = "revoked", nullable = false)
    private boolean revoked = false;
    
    @Column(name = "expiry_date")
    private Instant expiryDate;
    

	public SecuraLoginLog() {
		super();
	}

	public SecuraLoginLog(String profileId, String sessionId, String device, String locationIp, LocalDateTime creatTs,
			LocalDateTime lastUpdtTs, Integer loginAttempt, String refreshToken, boolean revoked, Instant expiryDate) {
		super();
		this.profileId = profileId;
		this.sessionId = sessionId;
		this.device = device;
		this.locationIp = locationIp;
		this.creatTs = creatTs;
		this.lastUpdtTs = lastUpdtTs;
		this.loginAttempt = loginAttempt;
		this.refreshToken = refreshToken;
		this.revoked = revoked;
		this.expiryDate = expiryDate;
	}

	public Instant getExpiryDate() {
		return expiryDate;
	}

	public void setExpiryDate(Instant expiryDate) {
		this.expiryDate = expiryDate;
	}

	public boolean isRevoked() {
		return revoked;
	}

	public void setRevoked(boolean revoked) {
		this.revoked = revoked;
	}

	public String getProfileId() {
		return profileId;
	}

	public void setProfileId(String profileId) {
		this.profileId = profileId;
	}

	public String getSessionId() {
		return sessionId;
	}

	public void setSessionId(String sessionId) {
		this.sessionId = sessionId;
	}

	public String getDevice() {
		return device;
	}

	public void setDevice(String device) {
		this.device = device;
	}

	public String getLocationIp() {
		return locationIp;
	}

	public void setLocationIp(String locationIp) {
		this.locationIp = locationIp;
	}

	public LocalDateTime getCreatTs() {
		return creatTs;
	}

	public void setCreatTs(LocalDateTime creatTs) {
		this.creatTs = creatTs;
	}

	public LocalDateTime getLastUpdtTs() {
		return lastUpdtTs;
	}

	public void setLastUpdtTs(LocalDateTime lastUpdtTs) {
		this.lastUpdtTs = lastUpdtTs;
	}

	public Integer getLoginAttempt() {
		return loginAttempt;
	}

	public void setLoginAttempt(Integer loginAttempt) {
		this.loginAttempt = loginAttempt;
	}

	public String getRefreshToken() {
		return refreshToken;
	}

	public void setRefreshToken(String refreshToken) {
		this.refreshToken = refreshToken;
	}


}
