package com.veryplace.feedback.internal.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportDecisionRepository extends JpaRepository<ReportDecisionEntity, UUID> {

    /** The newest first. */
    List<ReportDecisionEntity> findAllByCaseIdOrderByIdDesc(UUID caseId);
}
