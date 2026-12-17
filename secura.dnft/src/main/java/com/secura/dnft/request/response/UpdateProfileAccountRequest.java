package com.secura.dnft.request.response;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UpdateProfileAccountRequest extends GetProfileAccountRequest {
    private String position;
    private String role;
    private String jobeposition;
    private String flatId;
    private String status;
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
    
    
    
}
