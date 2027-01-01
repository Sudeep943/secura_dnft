package com.secura.dnft.request.response;

import java.util.List;
import java.util.Map;

import lombok.Data;

public class ConfigureWorklistRequest {
	private GenericHeader genericHeader;
	private Map<String, List<String>> workListAssignmentConfig;
	public GenericHeader getGenericHeader() {
		return genericHeader;
	}
	public void setGenericHeader(GenericHeader genericHeader) {
		this.genericHeader = genericHeader;
	}
	public Map<String, List<String>> getWorkListAssignmentConfig() {
		return workListAssignmentConfig;
	}
	public void setWorkListAssignmentConfig(Map<String, List<String>> workListAssignmentConfig) {
		this.workListAssignmentConfig = workListAssignmentConfig;
	}
	
	
	
}
