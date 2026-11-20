package com.amu.aichat.repository;

import com.amu.aichat.model.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, String> {

    @Query("SELECT c FROM Conversation c ORDER BY c.updatedAt DESC")
    List<Conversation> findAllOrderByUpdatedAtDesc();
}
