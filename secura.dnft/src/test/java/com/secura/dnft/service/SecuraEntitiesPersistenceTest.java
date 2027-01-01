package com.secura.dnft.service;
class SecuraEntitiesPersistenceTest {}
//package com.secura.dnft.service;
//
//import static org.junit.jupiter.api.Assertions.assertEquals;
//import static org.junit.jupiter.api.Assertions.assertNotNull;
//import static org.junit.jupiter.api.Assertions.assertTrue;
//
//import java.time.LocalDate;
//import java.util.List;
//import java.util.Map;
//
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.SpringBootConfiguration;
//import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
//import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
//import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
//import org.springframework.boot.persistence.autoconfigure.EntityScan;
//import org.springframework.context.annotation.ComponentScan;
//import org.springframework.context.annotation.FilterType;
//import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
//import org.springframework.test.context.ContextConfiguration;
//import org.springframework.test.context.TestPropertySource;
//
//import com.secura.dnft.dao.SecuraDesignationRepository;
//import com.secura.dnft.dao.SecuraEmployeesRepository;
//import com.secura.dnft.dao.SecuraIdsRepository;
//import com.secura.dnft.dao.SecuraVendorsRepository;
//import com.secura.dnft.dao.SecuraWorkListAssignedRepository;
//import com.secura.dnft.dao.SecuraWorkListConfigRepository;
//import com.secura.dnft.entity.*;
//
//import jakarta.persistence.EntityManager;
//
//@DataJpaTest
//@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
//@ContextConfiguration(classes = SecuraEntitiesPersistenceTest.Config.class)
//@TestPropertySource(properties = {
//        "spring.datasource.url=jdbc:h2:mem:securaentities;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
//        "spring.jpa.hibernate.ddl-auto=create-drop"
//})
////class SecuraEntitiesPersistenceTest {
////    @SpringBootConfiguration
////    @EnableAutoConfiguration
////    @EntityScan(basePackageClasses = SecuraWorkListConfig.class)
////    @EnableJpaRepositories(basePackageClasses = SecuraWorkListConfigRepository.class,
////            includeFilters = @ComponentScan.Filter(type = FilterType.REGEX,
////                    pattern = "com\\.secura\\.dnft\\.dao\\.Secura(WorkListConfig|WorkListAssigned|Vendors|Employees|Designation|Ids)Repository"),
////            excludeFilters = @ComponentScan.Filter(type = FilterType.REGEX,
////                    pattern = "com\\.secura\\.dnft\\.dao\\.(?!Secura(WorkListConfig|WorkListAssigned|Vendors|Employees|Designation|Ids)Repository$).*"))
////    static class Config {
////    }
////
////    @Autowired private SecuraWorkListConfigRepository configs;
////    @Autowired private SecuraWorkListAssignedRepository assignments;
////    @Autowired private SecuraVendorsRepository vendors;
////    @Autowired private SecuraEmployeesRepository employees;
////    @Autowired private SecuraDesignationRepository designations;
////    @Autowired private SecuraIdsRepository ids;
////    @Autowired private EntityManager entityManager;
////
////    @Test
////    void persistsStringProfileListsForEachApartment() {
////        SecuraWorkListConfig config = new SecuraWorkListConfig();
////        config.setApartmentId("A1");
////        config.setWorklistType("review");
////        config.setAssignedProfilesList(List.of("P1", "P2"));
////        configs.saveAndFlush(config);
////        entityManager.clear();
////
////        SecuraWorkListConfig saved = configs.findById(new SecuraWorkListConfigId("A1", "review")).orElseThrow();
////        assertEquals(List.of("P1", "P2"), saved.getAssignedProfilesList());
////        assertTrue(configs.findById(new SecuraWorkListConfigId("A2", "review")).isEmpty());
////    }
////
////    @Test
////    void persistsCompositeKeysJsonAndEntityFields() {
////        SecuraWorkListConfig config = new SecuraWorkListConfig();
////        config.setApartmentId("A1");
////        config.setWorklistType("repair");
////        config.setAssignedProfilesList(List.of("P1", Map.of("profileId", "P2")));
////        config.setDescription("Repairs");
////        configs.save(config);
////
////        SecuraWorkListAssigned assignment = new SecuraWorkListAssigned();
////        assignment.setApartmentId("A1");
////        assignment.setWorklistId("W1");
////        assignment.setProfileId("P1");
////        assignment.setType("repair");
////        assignments.save(assignment);
////
////        SecuraVendors vendor = new SecuraVendors();
////        vendor.setApartmentId("A1");
////        vendor.setVendorId("V1");
////        vendor.setDateOfStart(LocalDate.of(2024, 1, 2));
////        vendor.setVerificationStatus(true);
////        vendor.setListOfDocuments(List.of(Map.of("documentId", "D1")));
////        vendors.save(vendor);
////
////        SecuraEmployees employee = new SecuraEmployees();
////        employee.setApartmentId("A1");
////        employee.setProfileId("P1");
////        employee.setVendorId("V1");
////        employee.setDocuments("D1");
////        employees.save(employee);
////
////        SecuraDesignation designation = new SecuraDesignation();
////        designation.setApartmentId("A1");
////        designation.setDesignationId("D1");
////        designation.setTotalPosition(5);
////        designation.setCurrentNoOfEmployees(2);
////        designations.save(designation);
////
////        SecuraIds proof = new SecuraIds();
////        proof.setApartmentId("A1");
////        proof.setProfileId("P1");
////        proof.setIdProofNo("123");
////        proof.setIdDoc("document");
////        ids.save(proof);
////
////        entityManager.flush();
////        entityManager.clear();
////
////        SecuraWorkListConfig savedConfig = configs.findById(new SecuraWorkListConfigId("A1", "repair")).orElseThrow();
////        assertEquals(List.of("P1", Map.of("profileId", "P2")), savedConfig.getAssignedProfilesList());
////        assertNotNull(savedConfig.getLastUpdatedAt());
////        assertTrue(configs.findById(new SecuraWorkListConfigId("A2", "repair")).isEmpty());
////
////        SecuraWorkListAssigned savedAssignment = assignments.findById(new SecuraWorkListAssignedId("A1", "W1", "P1")).orElseThrow();
////        assertEquals("repair", savedAssignment.getType());
////        assertNotNull(savedAssignment.getCreatedAt());
////        assertTrue(assignments.findById(new SecuraWorkListAssignedId("A1", "W1", "P2")).isEmpty());
////
////        SecuraVendors savedVendor = vendors.findById(new SecuraVendorsId("A1", "V1")).orElseThrow();
////        assertEquals(List.of(Map.of("documentId", "D1")), savedVendor.getListOfDocuments());
////        assertEquals(LocalDate.of(2024, 1, 2), savedVendor.getDateOfStart());
////        assertEquals(Boolean.TRUE, savedVendor.getVerificationStatus());
////        assertEquals("D1", employees.findById(new SecuraEmployeesId("A1", "P1")).orElseThrow().getDocuments());
////        assertEquals(2, designations.findById(new SecuraDesignationId("A1", "D1")).orElseThrow().getCurrentNoOfEmployees());
////        assertEquals("123", ids.findById(new SecuraIdsId("A1", "P1")).orElseThrow().getIdProofNo());
////    }
//}
