package com.chat.server.service

import com.chat.proto.ChatMessage
import com.chat.proto.ChatServiceGrpc
import com.chat.proto.GetHistoryRequest
import com.chat.proto.GetHistoryResponse
import com.chat.proto.SendMessageRequest
import com.chat.proto.SendMessageResponse
import com.chat.proto.SubscribeRequest
import com.chat.server.entity.Message
import com.chat.server.repository.MessageRepository
import io.grpc.stub.StreamObserver
import net.devh.boot.grpc.server.service.GrpcService
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

@GrpcService
class ChatGrpcService(
    private val messageRepository: MessageRepository
) : ChatServiceGrpc.ChatServiceImplBase() {

    private val log = LoggerFactory.getLogger(ChatGrpcService::class.java)

    // room -> list of active subscriber observers
    private val subscribers =
        ConcurrentHashMap<String, CopyOnWriteArrayList<StreamObserver<ChatMessage>>>()

    override fun sendMessage(
        request: SendMessageRequest,
        responseObserver: StreamObserver<SendMessageResponse>
    ) {
        val saved = persist(request)
        val chatMsg = toProto(saved)
        broadcast(request.room, chatMsg)
        val resp = SendMessageResponse.newBuilder()
            .setSuccess(true)
            .setMessageId(saved.id)
            .build()
        responseObserver.onNext(resp)
        responseObserver.onCompleted()
        log.info("[{}] {} -> {}", request.room, request.username, request.content)
    }

    override fun subscribe(
        request: SubscribeRequest,
        responseObserver: StreamObserver<ChatMessage>
    ) {
        val room = request.room
        log.info("{} joined room '{}'", request.username, room)
        addSubscriber(room, responseObserver)
        sendHistory(room, responseObserver)
        // stream stays open; messages pushed via broadcast()
    }

    override fun getHistory(
        request: GetHistoryRequest,
        responseObserver: StreamObserver<GetHistoryResponse>
    ) {
        val msgs = messageRepository.findTop50ByRoomOrderByTimestampAsc(request.room)
        val proto = msgs.map { toProto(it) }
        val resp = GetHistoryResponse.newBuilder().addAllMessages(proto).build()
        responseObserver.onNext(resp)
        responseObserver.onCompleted()
    }

    // ── helpers ────────────────────────────────────────────────────────────

    private fun persist(req: SendMessageRequest): Message {
        val msg = Message(
            username  = req.username,
            content   = req.content,
            room      = req.room,
            timestamp = System.currentTimeMillis()
        )
        return messageRepository.save(msg)
    }

    private fun toProto(msg: Message): ChatMessage =
        ChatMessage.newBuilder()
            .setMessageId(msg.id)
            .setUsername(msg.username)
            .setContent(msg.content)
            .setRoom(msg.room)
            .setTimestamp(msg.timestamp)
            .build()

    private fun addSubscriber(room: String, observer: StreamObserver<ChatMessage>) {
        subscribers.getOrPut(room) { CopyOnWriteArrayList() }.add(observer)
    }

    private fun sendHistory(room: String, observer: StreamObserver<ChatMessage>) {
        val history = messageRepository.findTop50ByRoomOrderByTimestampAsc(room)
        history.forEach { msg ->
            runCatching { observer.onNext(toProto(msg)) }
        }
    }

    private fun broadcast(room: String, msg: ChatMessage) {
        val list = subscribers[room] ?: return
        val dead = mutableListOf<StreamObserver<ChatMessage>>()
        list.forEach { obs ->
            try {
                obs.onNext(msg)
            } catch (e: Exception) {
                log.warn("Subscriber gone, removing: {}", e.message)
                dead.add(obs)
            }
        }
        list.removeAll(dead)
    }
}