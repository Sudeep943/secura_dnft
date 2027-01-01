package com.secura.dnft.dao;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.secura.dnft.entity.SecuraWorkListConfig;
import com.secura.dnft.entity.SecuraWorkListConfigId;

public interface SecuraWorkListConfigRepository extends JpaRepository<SecuraWorkListConfig, SecuraWorkListConfigId> {
	
	List<SecuraWorkListConfig> findByApartmentId(String apartmentId);
	
}
