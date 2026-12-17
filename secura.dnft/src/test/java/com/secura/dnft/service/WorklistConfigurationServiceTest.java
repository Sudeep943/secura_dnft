package com.secura.dnft.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.secura.dnft.dao.SecuraWorkListConfigRepository;
import com.secura.dnft.entity.SecuraWorkListConfig;
import com.secura.dnft.entity.SecuraWorkListConfigId;
import com.secura.dnft.request.response.ConfigureWorklistRequest;
import com.secura.dnft.request.response.ConfigureWorklistResponse;
import com.secura.dnft.request.response.GenericHeader;
import com.secura.dnft.request.response.GetWorklistAssignedProfileListRequest;
import com.secura.dnft.request.response.GetWorklistAssignedProfileListResponse;

import jakarta.persistence.EntityNotFoundException;

@ExtendWith(MockitoExtension.class)
class WorklistConfigurationServiceTest {
	@Mock
	private SecuraWorkListConfigRepository repository;

	@InjectMocks
	private WorklistService service;

	private GenericHeader header() {
		GenericHeader header = new GenericHeader();
		header.setApartmentId("APT-1");
		header.setUserId("USER-1");
		return header;
	}

	@Test
	void configureCreatesAndUpdatesWithinApartment() {
		SecuraWorkListConfig existing = new SecuraWorkListConfig();
		existing.setApartmentId("APT-1");
		existing.setWorklistType("repair");
		existing.setDescription("Preserved");
		existing.setAssignedProfilesList(List.of("old"));
		when(repository.findById(new SecuraWorkListConfigId("APT-1", "repair"))).thenReturn(Optional.of(existing));
		when(repository.findById(new SecuraWorkListConfigId("APT-1", "review"))).thenReturn(Optional.empty());
		Map<String, List<String>> assignments = new LinkedHashMap<>();
		assignments.put("repair", List.of("P1", "P2"));
		assignments.put("review", List.of());
		ConfigureWorklistRequest request = new ConfigureWorklistRequest();
		request.setGenericHeader(header());
		request.setWorkListAssignmentConfig(assignments);

		ConfigureWorklistResponse response = service.configureWorklist(request);

		ArgumentCaptor<SecuraWorkListConfig> captor = ArgumentCaptor.forClass(SecuraWorkListConfig.class);
		verify(repository, org.mockito.Mockito.times(2)).save(captor.capture());
		assertSame(existing, captor.getAllValues().get(0));
		assertEquals("Preserved", existing.getDescription());
		assertEquals(List.of("P1", "P2"), existing.getAssignedProfilesList());
		SecuraWorkListConfig created = captor.getAllValues().get(1);
		assertEquals("APT-1", created.getApartmentId());
		assertEquals("review", created.getWorklistType());
		assertEquals(List.of(), created.getAssignedProfilesList());
		assertEquals("USER-1", existing.getLastUpdatedBy());
		assertEquals("USER-1", created.getLastUpdatedBy());
		assertEquals("WORKLIST_ASSIGNMENTS_CONFIGURED", response.getMessageCode());
	}

	@Test
	void rejectsInvalidInputBeforeWriting() {
		ConfigureWorklistRequest request = new ConfigureWorklistRequest();
		request.setGenericHeader(header());
		Map<String, List<String>> assignments = new LinkedHashMap<>();
		assignments.put("repair", List.of("P1"));
		assignments.put("review", List.of(""));
		request.setWorkListAssignmentConfig(assignments);
		assertThrows(IllegalArgumentException.class, () -> service.configureWorklist(request));
		verify(repository, never()).save(any());

		request.setGenericHeader(null);
		assertThrows(IllegalArgumentException.class, () -> service.configureWorklist(request));
	}

	@Test
	void fetchesAssignedProfilesUsingCompositeKey() {
		SecuraWorkListConfig config = new SecuraWorkListConfig();
		config.setAssignedProfilesList(List.of("P1", "P2"));
		when(repository.findById(new SecuraWorkListConfigId("APT-1", "repair"))).thenReturn(Optional.of(config));
		GetWorklistAssignedProfileListRequest request = new GetWorklistAssignedProfileListRequest();
		request.setGenericHeader(header());
		request.setWorklistType("repair");

		GetWorklistAssignedProfileListResponse response = service.getWorklistAssignedProfileList(request);

		assertEquals(List.of("P1", "P2"), response.getAssignedProfilesList());
		assertEquals("WORKLIST_ASSIGNED_PROFILES_FETCHED", response.getMessageCode());
	}

	@Test
	void reportsMissingAndMalformedConfiguration() {
		GetWorklistAssignedProfileListRequest request = new GetWorklistAssignedProfileListRequest();
		request.setGenericHeader(header());
		request.setWorklistType("repair");
		SecuraWorkListConfigId id = new SecuraWorkListConfigId("APT-1", "repair");
		SecuraWorkListConfig config = new SecuraWorkListConfig();
		config.setAssignedProfilesList(List.of(Map.of("profileId", "P1")));
		when(repository.findById(id)).thenReturn(Optional.empty(), Optional.of(config));
		assertThrows(EntityNotFoundException.class, () -> service.getWorklistAssignedProfileList(request));
		assertThrows(IllegalStateException.class, () -> service.getWorklistAssignedProfileList(request));
		request.setWorklistType(" ");
		assertThrows(IllegalArgumentException.class, () -> service.getWorklistAssignedProfileList(request));
	}
}
