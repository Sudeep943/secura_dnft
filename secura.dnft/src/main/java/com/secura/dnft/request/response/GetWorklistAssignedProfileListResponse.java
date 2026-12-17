package com.secura.dnft.request.response;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GetWorklistAssignedProfileListResponse extends GenericResponse {
	private List<String> assignedProfilesList;
}
