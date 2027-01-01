package com.secura.dnft.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import com.secura.dnft.entity.SecuraWorkListAssigned;
import com.secura.dnft.entity.SecuraWorkListAssignedId;

public interface SecuraWorkListAssignedRepository extends JpaRepository<SecuraWorkListAssigned, SecuraWorkListAssignedId> {
	
	List<SecuraWorkListAssigned> findByProfileIdAndApartmentId(String profileId, String apartmentId);
	
	@Transactional
    void deleteByWorklistIdAndApartmentId(String worklistId, String apartmentId);
}
