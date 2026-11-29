package com.bms.backend.repository;

import com.bms.backend.entity.QuarantineEntry;
import com.bms.backend.model.QuarantineResolution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuarantineEntryRepository extends JpaRepository<QuarantineEntry, Integer> {
    List<QuarantineEntry> findByResolutionOrderByCreatedAtDesc(QuarantineResolution resolution);
}
