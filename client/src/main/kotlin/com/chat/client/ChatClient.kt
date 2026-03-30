package com.chat.client

import com.chat.proto.ChatMessage
import com.chat.proto.ChatServiceGrpc
import com.chat.proto.SendMessageRequest
import com.chat.proto.SubscribeRequest
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import io.grpc.stub.StreamObserver
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Scanner

// ── connection ────────────────────────────────────────────────────────────────

fun buildChannel(host: String, port: Int): ManagedChannel =
    ManagedChannelBuilder.forAddress(host, port)
        .usePlaintext()
        .build()

// ── subscription ──────────────────────────────────────────────────────────────

fun subscribe(
    asyncStub: ChatServiceGrpc.ChatServiceStub,
    username: String,
    room: String
) {
    val req = SubscribeRequest.newBuilder()
        .setUsername(username)
        .setRoom(room)
        .build()

    asyncStub.subscribe(req, object : StreamObserver<ChatMessage> {
        private val fmt = SimpleDateFormat("HH:mm:ss")

        override fun onNext(msg: ChatMessage) {
            val time = fmt.format(Date(msg.timestamp))
            // print on its own line; blank line keeps readability when user is typing
            println()
            println("[${time}] ${msg.username}: ${msg.content}")
            print("> ")
        }

        override fun onError(t: Throwable) {
            println("\n[System] Stream error: ${t.message}")
        }

        override fun onCompleted() {
            println("\n[System] Server closed the stream.")
        }
    })
}

// ── send ──────────────────────────────────────────────────────────────────────

fun sendMsg(
    blockingStub: ChatServiceGrpc.ChatServiceBlockingStub,
    username: String,
    room: String,
    text: String
) {
    val req = SendMessageRequest.newBuilder()
        .setUsername(username)
        .setContent(text)
        .setRoom(room)
        .build()
    blockingStub.sendMessage(req)
}

// ── prompt ────────────────────────────────────────────────────────────────────

fun readCredentials(): Pair<String, String> {
    print("Username: ")
    val user = readLine()?.trim().takeIf { !it.isNullOrBlank() } ?: "user${(100..999).random()}"
    print("Room [general]: ")
    val roomIn = readLine()?.trim()
    val room = if (roomIn.isNullOrBlank()) "general" else roomIn
    return user to room
}

// ── main ──────────────────────────────────────────────────────────────────────

fun main() {
    val (username, room) = readCredentials()

    val channel = buildChannel("localhost", 9090)
    val blockingStub = ChatServiceGrpc.newBlockingStub(channel)
    val asyncStub    = ChatServiceGrpc.newStub(channel)

    println("\n=== Connected as '$username' in room '$room' ===")
    println("Type a message and press Enter. Type /quit to exit.\n")

    subscribe(asyncStub, username, room)
    Thread.sleep(300) // let history flush before prompt appears

    print("> ")
    val scanner = Scanner(System.`in`)

    while (scanner.hasNextLine()) {
        val line = scanner.nextLine().trim()
        if (line == "/quit") break
        if (line.isBlank()) {
            print("> ")
            continue
        }
        try {
            sendMsg(blockingStub, username, room, line)
        } catch (e: Exception) {
            println("[Error] Could not send: ${e.message}")
        }
        print("> ")
    }

    println("\nBye!")
    channel.shutdown()
}