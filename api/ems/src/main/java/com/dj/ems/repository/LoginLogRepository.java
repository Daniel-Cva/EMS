package com.dj.ems.repository;

import com.dj.ems.entity.LoginLog;

import com.dj.ems.dto.LoginLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoginLogRepository extends JpaRepository<LoginLog, Long> {
    @Query("""
            select new com.dj.ems.dto.LoginLogResponse(l.id, l.userId, l.username, l.success, l.failureReason,
                l.ipAddress, l.userAgent, l.loggedAt)
            from LoginLog l
            where (:username is null or l.username = :username)
                and (:success is null or l.success = :success)
            """)
    Page<LoginLogResponse> search(String username, Boolean success, Pageable page);
}
