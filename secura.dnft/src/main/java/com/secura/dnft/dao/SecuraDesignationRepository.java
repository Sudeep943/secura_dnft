package com.secura.dnft.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import com.secura.dnft.entity.SecuraDesignation;
import com.secura.dnft.entity.SecuraDesignationId;

public interface SecuraDesignationRepository extends JpaRepository<SecuraDesignation, SecuraDesignationId> {
}
