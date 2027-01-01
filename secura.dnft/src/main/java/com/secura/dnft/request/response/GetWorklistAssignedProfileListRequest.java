package com.secura.dnft.request.response;

import lombok.Data;

@Data
public class GetWorklistAssignedProfileListRequest {
	private GenericHeader genericHeader;
	private String worklistType;
	public GenericHeader getGenericHeader() {
		return genericHeader;
	}
	public void setGenericHeader(GenericHeader genericHeader) {
		this.genericHeader = genericHeader;
	}
	public String getWorklistType() {
		return worklistType;
	}
	public void setWorklistType(String worklistType) {
		this.worklistType = worklistType;
	}
}
