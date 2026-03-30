# Real-Time Chat App with Kotlin, gRPC & Postgres 🚀

Hey there! 👋 I've put together this super cool real-time chat application using Kotlin, Spring Boot on the server side, gRPC for lightning-fast communication, and PostgreSQL to store all those messages. It's got live messaging where you can have multiple people in the same room chatting back and forth in real time – perfect for learning gRPC streaming!

## What You'll Need
- JDK 17 or higher
- Docker and Docker Compose (for the database)
- Gradle (the project uses gradle wrapper in client, plain gradle in server)

---

## Let's Get It Running!

### Step 1: Fire Up PostgreSQL
This spins up the database in the background.

```bash
docker-compose up -d
```

---

### Step 2: Build & Start the Server
Head into the server folder and build/run it. The server will listen for gRPC connections on **port 9090**.

```bash
cd server
gradle build
gradle bootRun -Duser.timezone="Asia/Kolkata"
```

---

### Step 3: Build the Client JAR
Switch to the client side and create the runnable JAR.

```bash
cd client
./gradlew shadowJar
# This creates: client/build/libs/chat-client-0.0.1-SNAPSHOT.jar
```

---

### Step 4: Test It Out with Two Clients!
Time for the fun part – let's chat!

**Terminal A:**
```bash
java -jar client/build/libs/chat-client-0.0.1-SNAPSHOT.jar
# Username: Alice
# Room [general]: general (or pick your own!)
```

**Terminal B:**
```bash
java -jar client/build/libs/chat-client-0.0.1-SNAPSHOT.jar
# Username: Bob
# Room [general]: general
```

Type away in one terminal, and watch messages appear instantly in both. Magic! ✨

![App working demo](Working.png)

---

## How It All Works Under the Hood
Here's the flow:

```
Client A ──sendMessage──► Server ──saves to Postgres
                               └──broadcasts──► all subscribers in room
                                                   ├── Client A (sees own msg)
                                                   └── Client B (sees msg)
```

- **Subscribe RPC**: This is a server-streaming call that stays open forever. When you join a room, it sends message history first, then pushes live updates.
- **SendMessage RPC**: Simple unary call – saves to the database, then broadcasts to everyone subscribed to that room.
- **Broadcasting**: Uses an in-memory `ConcurrentHashMap<room, CopyOnWriteArrayList<StreamObserver>>` to keep track of active clients per room. Handles dead connections gracefully by removing failed observers.