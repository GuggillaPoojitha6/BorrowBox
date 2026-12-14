package com.borrowbox.repository;

import com.borrowbox.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @Query("SELECT c FROM Conversation c WHERE c.owner.userId = :userId OR c.borrower.userId = :userId ORDER BY c.updatedAt DESC")
    List<Conversation> findByParticipant(@Param("userId") Long userId);

    Optional<Conversation> findFirstByItemProductIdAndOwnerUserIdAndBorrowerUserId(Long itemId, Long ownerId, Long borrowerId);

    List<Conversation> findAllByOrderByUpdatedAtDesc();
}
