package com.chat.server.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "messages")
class Message(

    @Id
    val id: String = UUID.randomUUID().toString(),

    @Column(nullable = false)
    val username: String = "",

    @Column(nullable = false, columnDefinition = "TEXT")
    val content: String = "",

    @Column(nullable = false)
    val room: String = "",

    @Column(nullable = false)
    val timestamp: Long = System.currentTimeMillis()
)