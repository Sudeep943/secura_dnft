package com.secura.dnft.request.response;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

public class GetWorklistAssignedProfileListResponse extends GenericResponse {
	private List<String> assignedProfilesList;

	public List<String> getAssignedProfilesList() {
		return assignedProfilesList;
	}

	public void setAssignedProfilesList(List<String> assignedProfilesList) {
		this.assignedProfilesList = assignedProfilesList;
	}
	
	
}
