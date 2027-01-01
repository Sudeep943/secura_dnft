package com.secura.dnft.dao;


import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.secura.dnft.entity.SecuraLoginLog;
import com.secura.dnft.entity.SecuraLoginLogId;

@Repository
public interface SecuraLoginLogRepository extends JpaRepository<SecuraLoginLog, SecuraLoginLogId> {
	
	Optional<SecuraLoginLog> findByRefreshToken(String refreshToken);

    @Modifying
    @Query("UPDATE SecuraLoginLog s SET s.revoked = true WHERE s.sessionId = :sessionId AND s.revoked = false")
    void revokeAllBySessionId(@Param("sessionId") String sessionId);
    
    List<SecuraLoginLog> findListByProfileId(String profileId);
    
    Optional<SecuraLoginLog> findByProfileIdAndDevice(String profileId, String device);
}