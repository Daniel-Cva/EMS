package com.dj.ems.repository;

import com.dj.ems.entity.AppUser;
import com.dj.ems.entity.Role;

import java.util.Optional;

import jakarta.persistence.LockModeType;
import com.dj.ems.dto.UserResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {
    @Query("""
            select new com.dj.ems.dto.UserResponse(a.id, a.username, a.fullName, a.email, a.role,
                a.enabled, a.lastLoginAt)
            from AppUser a
            """)
    Page<UserResponse> listUsers(Pageable page);

    boolean existsByRole(Role role);

    boolean existsByUsernameAndEnabledTrueAndRoleAndTokenVersion(String username, Role role, long tokenVersion);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from AppUser account where account.id = :id and account.role = :role")
    Optional<AppUser> findByIdAndRoleForUpdate(long id, Role role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from AppUser account where account.username = :username")
    Optional<AppUser> findForLogin(@Param("username") String username);
}
