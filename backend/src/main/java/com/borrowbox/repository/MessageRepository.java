package com.borrowbox.repository;

import com.borrowbox.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByConversationConversationIdOrderByCreatedAtAsc(Long conversationId);

    long countByConversationConversationIdAndSenderUserIdNotAndIsReadFalse(Long conversationId, Long userId);

    @Modifying
    @Query("UPDATE Message m SET m.isRead = true WHERE m.conversation.conversationId = :conversationId AND m.sender.userId <> :userId AND m.isRead = false")
    int markConversationMessagesRead(@Param("conversationId") Long conversationId, @Param("userId") Long userId);

    OptionalMessageHolder findFirstByConversationConversationIdOrderByCreatedAtDesc(Long conversationId);

    interface OptionalMessageHolder {
        String getContent();
        java.time.Instant getCreatedAt();
    }
}
