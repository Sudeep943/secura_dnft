package com.secura.dnft.dao;

import org.springframework.data.jpa.repository.JpaRepository;

import com.secura.dnft.entity.SecuraEmployees;
import com.secura.dnft.entity.SecuraEmployeesId;

public interface SecuraEmployeesRepository extends JpaRepository<SecuraEmployees, SecuraEmployeesId> {
}
