package com.secura.dnft.request.response;

import java.util.List;
import java.util.Map;

import lombok.Data;

@Data
public class ConfigureWorklistRequest {
	private GenericHeader genericHeader;
	private Map<String, List<String>> workListAssignmentConfig;
}
