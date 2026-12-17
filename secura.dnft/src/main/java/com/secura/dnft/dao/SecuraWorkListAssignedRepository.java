package com.secura.dnft.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import com.secura.dnft.entity.SecuraWorkListAssigned;
import com.secura.dnft.entity.SecuraWorkListAssignedId;

public interface SecuraWorkListAssignedRepository extends JpaRepository<SecuraWorkListAssigned, SecuraWorkListAssignedId> {
}
