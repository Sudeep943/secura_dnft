package com.secura.dnft.request.response;

import lombok.Data;

@Data
public class GetWorklistAssignedProfileListRequest {
	private GenericHeader genericHeader;
	private String worklistType;
}
