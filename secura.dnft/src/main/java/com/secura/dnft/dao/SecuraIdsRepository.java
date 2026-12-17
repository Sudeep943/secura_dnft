package com.secura.dnft.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import com.secura.dnft.entity.SecuraIds;
import com.secura.dnft.entity.SecuraIdsId;

public interface SecuraIdsRepository extends JpaRepository<SecuraIds, SecuraIdsId> {
}
