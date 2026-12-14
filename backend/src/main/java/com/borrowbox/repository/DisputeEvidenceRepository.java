package com.borrowbox.repository;

import com.borrowbox.entity.DisputeEvidence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DisputeEvidenceRepository extends JpaRepository<DisputeEvidence, Long> {
    List<DisputeEvidence> findByDisputeDisputeIdOrderByUploadedAtAsc(Long disputeId);
}
