package com.chat.server.repository

import com.chat.server.entity.Message
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface MessageRepository : JpaRepository<Message, String> {
    fun findTop50ByRoomOrderByTimestampAsc(room: String): List<Message>
}