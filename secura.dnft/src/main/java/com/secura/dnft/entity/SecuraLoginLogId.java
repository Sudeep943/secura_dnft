package com.secura.dnft.entity;


import java.io.Serializable;
import java.util.Objects;

public class SecuraLoginLogId implements Serializable {

    private static final long serialVersionUID = 1L;

    private String profileId;
    private String device;

    public SecuraLoginLogId() {
    }

    public SecuraLoginLogId(String profileId, String device) {
        this.profileId = profileId;
        this.device = device;
    }

    public String getProfileId() {
        return profileId;
    }

    public void setProfileId(String profileId) {
        this.profileId = profileId;
    }

    public String getDevice() {
        return device;
    }

    public void setDevice(String device) {
        this.device = device;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SecuraLoginLogId that = (SecuraLoginLogId) o;
        return Objects.equals(profileId, that.profileId)
                && Objects.equals(device, that.device);
    }

    @Override
    public int hashCode() {
        return Objects.hash(profileId, device);
    }
}