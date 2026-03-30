package com.chat.server
import java.util.TimeZone

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class ChatServerApplication

fun main(args: Array<String>) {
    System.setProperty("user.timezone", "Asia/Kolkata")
    runApplication<ChatServerApplication>(*args)
}