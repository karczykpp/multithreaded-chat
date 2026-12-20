# Multithreaded Chat

[![CI](https://github.com/karczykpp/multithreaded-chat/actions/workflows/ci.yml/badge.svg)](https://github.com/karczykpp/multithreaded-chat/actions/workflows/ci.yml)

A real-time chat server in plain Java 21: raw TCP sockets, virtual threads and PostgreSQL, with no framework.
It is a rewrite of my earlier C++ chat. I built it without Spring on purpose, to handle threads, connections and SQL myself.

<!-- TODO: screen recording of two clients talking -->

## Features

- registration and login, passwords hashed with BCrypt
- private messages delivered in real time
- messages to offline users are saved and wait in the conversation history
- user list with live online/offline status
- desktop client in Python

**Built with:** Java 21, PostgreSQL 16, JDBC, HikariCP, Jackson, JUnit 5, Testcontainers, Docker Compose, GitHub Actions

## Run it

You need Docker. This starts the server on port 1100 together with its database:

```bash
docker compose up --build
```

The client needs Python 3.11 or newer. Start it twice to talk between two accounts:

```bash
pip install -r client/requirements.txt
python3 client/app.py
```

## How it works

```
             reader thread                              writer thread
client A ──▶ ClientSession A ──▶ PostgreSQL
                    │
                    └──▶ outbox of client B (queue) ──▶ ClientSession B ──▶ client B
```

Each client has two virtual threads, both running inside its `ClientSession`.

**The reader** waits for the next line from the client, handles it and puts the answer in the queue:

```java
while ((line = in.readLine()) != null) {   // waits for the client
    send(handleSafely(line));              // puts the answer in this client's outbox
}
```

**The writer** waits for the queue and is the only thread that writes to the socket:

```java
while (true) {
    Response response = outbox.take();                  // waits for the queue
    out.println(mapper.writeValueAsString(response));   // sends it as JSON
}
```

When Anna writes to Bartek, Anna's reader saves the message and puts it in Bartek's outbox.
Bartek's writer takes it from there and sends it:

```java
receiver.get().send(new Response("NEW_MESSAGE", null, message.get()));   // runs in Anna's reader
```

`send` never waits. If the outbox is full, it closes that client's connection:

```java
if (!outbox.offer(response)) {
    client.close();
}
```

## Design decisions

**Every client has its own bounded queue and a writer thread.**
Without the queue, sending a message would mean writing directly to the receiver's socket, so one frozen
receiver could block everyone who writes to them. Now the sender only puts the message in a queue and moves on.
The queue holds 100 responses. If it fills up, the server disconnects that client instead of using more and more memory.
The writer is a separate thread because the reader is usually blocked, waiting for the next line from the client.

**Virtual threads instead of platform threads.**
A chat thread spends most of its time waiting. A waiting virtual thread releases its platform thread,
which can then run another virtual thread. With 200 connected clients the process used 22 platform threads,
compared to 410 with two platform threads per client. The code stays simple and blocking.

**The sender comes from the session, not from the JSON.**
After login the server remembers which user belongs to the connection. A request has no `from` field,
so a client cannot pretend to be someone else.

**Repositories are interfaces.**
`UserRepository` and `MessageRepository` each have a PostgreSQL implementation and an in-memory one for tests.
Server tests run without a database, and the implementation is chosen in one place, `Main`.
The SQL itself is tested against a real PostgreSQL in Testcontainers.

**The database sets the message time.**
A client could have a wrong clock or send a false time. The server sends UTC and the client converts it to local time.

## Protocol

One line is one JSON object. `requestId` is optional and is returned in the answer.

```
→ {"type":"LOGIN","requestId":"1","payload":{"username":"anna","password":"secret"}}
← {"type":"OK","requestId":"1"}

→ {"type":"SEND_MESSAGE","requestId":"2","payload":{"to":"bartek","content":"Hi!"}}
← {"type":"OK","requestId":"2"}
```

| Request | Payload | Answer |
|---|---|---|
| `REGISTER` | `username`, `password` | `OK` |
| `LOGIN` | `username`, `password` | `OK` |
| `SEND_MESSAGE` | `to`, `content` | `OK` |
| `GET_MESSAGES` | `with` | `OK` with a list of messages |
| `GET_USERS` | – | `OK` with a list of users |
| `PING` | – | `PONG` |

When something goes wrong, the answer is `ERROR` with a description in `payload`.

The server also sends events that nobody asked for:

```
← {"type":"NEW_MESSAGE","payload":{"from":"anna","content":"Hi!","sentAt":"2026-01-01T12:00:00Z"}}
← {"type":"USER_STATUS","payload":{"username":"anna","online":true}}
```

## Tests

```bash
mvn test
```

You need Java 21, Maven and a running Docker, because the repository tests start PostgreSQL in a container.

The tests connect to the server through real sockets. `LoadTest` connects 200 clients in 100 pairs and checks that
all 5,000 messages arrive. On my laptop this takes less than a second. It uses the in-memory repositories,
so it measures the server and its threads, not the database.

## Limitations

- Traffic is not encrypted. A public deployment would need TLS.
- One account can have one connection at a time.
- `GET_MESSAGES` returns the whole conversation. Long ones would need paging.
- Online users are kept in memory, so this works with a single server instance.
