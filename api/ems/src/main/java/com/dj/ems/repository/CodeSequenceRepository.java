package com.dj.ems.repository;

import java.util.Optional;

import com.dj.ems.entity.CodeSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CodeSequenceRepository extends JpaRepository<CodeSequence, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select counter from CodeSequence counter where counter.name = :name")
    Optional<CodeSequence> findForUpdate(String name);
}
