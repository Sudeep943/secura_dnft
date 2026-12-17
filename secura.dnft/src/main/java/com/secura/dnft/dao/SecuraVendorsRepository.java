package com.secura.dnft.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import com.secura.dnft.entity.SecuraVendors;
import com.secura.dnft.entity.SecuraVendorsId;

public interface SecuraVendorsRepository extends JpaRepository<SecuraVendors, SecuraVendorsId> {
}
