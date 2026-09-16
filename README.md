# Nova Server

Nova Server is a dependency-free Java implementation of HTTP/1.1 with the beginnings of WebSocket support. The project is intentionally built close to the networking layer so that TCP connections, byte buffers, protocol parsing, routing, and connection lifecycle are visible in the source code instead of being hidden behind a web framework.

The project is primarily a **learning and experimentation project**. The goal is not to compete with production servers such as Netty, Tomcat, Undertow, or nginx, but to understand how a server works from the socket level upward and to experiment with different I/O architectures.

---

## Project goals

Nova Server is being developed around a few core goals:

- Understand TCP server behavior directly from Java's networking APIs.
- Build HTTP parsing without relying on an HTTP framework.
- Understand how bytes become protocol messages and application requests.
- Implement routing and response generation from scratch.
- Understand blocking I/O and its thread-per-connection model.
- Build a separate Java NIO implementation using `Selector`, `SocketChannel`, `SelectionKey`, and `ByteBuffer`.
- Measure throughput, latency, and failure behavior under load.
- Eventually experiment with worker pools, multiple event loops, WebSocket communication, and lower-level Linux I/O mechanisms such as epoll.

---

# Current architecture

Nova Server currently contains two implementations:

1. **Blocking I/O implementation** — the original implementation based on `Socket`, `InputStream`, `OutputStream`, and a cached thread pool.
2. **NIO implementation** — a separate implementation based on `ServerSocketChannel`, `SocketChannel`, `Selector`, `SelectionKey`, and `ByteBuffer`.

The NIO implementation is intentionally being developed independently from the original blocking implementation. This keeps the networking model clear and makes it possible to compare the two architectures without forcing NIO abstractions into the old blocking code.

---

# NIO implementation

The current NIO server uses a single event-loop thread.

At a high level:

```text
                         TCP
                          │
                          ▼
                ServerSocketChannel
                          │
                          │ OP_ACCEPT
                          ▼
                     Selector
                          │
                          ▼
                     EventLoop
                    /            \
             OP_READ             OP_WRITE
                │                    │
                ▼                    ▼
          SocketChannel         SocketChannel
                │                    │
                ▼                    │
           ByteBuffer                │
                │                    │
                ▼                    │
          NioHttpParser              │
                │                    │
                ▼                    │
          NioHttpRequest             │
                │                    │
                ▼                    │
          NioHttpHandler             │
                │                    │
                ▼                    │
          NioRouteManager            │
                │                    │
                ▼                    │
          NioHttpEndpoint            │
                │                    │
                ▼                    │
          NioHttpResponse            │
                │                    │
                ▼                    │
        NioResponseWriter            │
                │                    │
                ▼                    │
          write ByteBuffer ──────────┘
```

## NIO connection lifecycle

A TCP connection follows this general lifecycle:

```text
Client
  │
  │ TCP connection
  ▼
ServerSocketChannel
  │
  │ accept()
  ▼
SocketChannel
  │
  │ configureBlocking(false)
  ▼
NioConnection
  │
  │ register(OP_READ)
  ▼
Selector
  │
  │ readable
  ▼
EventLoop
  │
  │ channel.read(ByteBuffer)
  ▼
NioHttpParser
  │
  │ complete request
  ▼
NioHttpHandler
  │
  ▼
NioHttpResponse
  │
  ▼
NioResponseWriter
  │
  ▼
write ByteBuffer
  │
  │ register OP_WRITE
  ▼
Selector
  │
  │ writable
  ▼
channel.write(ByteBuffer)
  │
  ▼
Client
```

---

## Selector

The NIO server uses one `Selector` to monitor registered channels.

A channel can be registered with interest operations such as:

- `OP_ACCEPT` — a server socket has an incoming connection available.
- `OP_READ` — a client socket has data available to read.
- `OP_WRITE` — a client socket can currently accept outgoing data.

The event loop waits with:

```java
selector.select();
```

The selector then provides the set of `SelectionKey` objects whose channels are ready for the operations being monitored.

The current implementation uses `OP_WRITE` only when a connection actually has response data waiting to be sent. This avoids continuously selecting sockets as writable when there is nothing to write.

---

## EventLoop

`EventLoop` is the central NIO coordination point.

Its responsibilities currently include:

1. Waiting for I/O readiness.
2. Accepting new TCP connections.
3. Registering client `SocketChannel`s with the selector.
4. Reading available bytes into connection buffers.
5. Passing bytes to the HTTP parser.
6. Passing parsed requests to the HTTP handler.
7. Encoding HTTP responses.
8. Registering `OP_WRITE` when response data is available.
9. Performing non-blocking writes.
10. Cleaning up disconnected connections.

The accept path drains all currently available connections rather than accepting only one connection per `OP_ACCEPT` notification.

---

## NioConnection

`NioConnection` stores application-level state associated with one TCP connection.

It currently contains:

- The `SocketChannel`.
- A read `ByteBuffer`.
- A write `ByteBuffer`.

The important distinction is that the `SocketChannel` represents the network connection, while `NioConnection` represents the server's state associated with that connection.

This makes it possible to attach the `NioConnection` to a `SelectionKey`:

```java
client.register(
        selector,
        SelectionKey.OP_READ,
        connection
);
```

Later, the event loop can recover the connection using:

```java
NioConnection connection =
        (NioConnection) key.attachment();
```

---

# ByteBuffer model

The NIO implementation uses `ByteBuffer` as the boundary between the network and the protocol parser.

The basic read sequence is:

```text
ByteBuffer in WRITE mode
        │
        │ channel.read(buffer)
        ▼
bytes written into buffer
        │
        │ flip()
        ▼
ByteBuffer in READ mode
        │
        │ parser consumes bytes
        ▼
remaining bytes
        │
        │ compact()
        ▼
ByteBuffer ready for another socket read
```

### `flip()`

After reading from the channel, the buffer is in write mode. `flip()` changes the limits and position so the bytes just received can be read by the parser.

### `compact()`

If the parser cannot consume everything, `compact()` preserves the remaining unread bytes and moves them to the beginning of the buffer. The buffer is then ready to receive more bytes from the network.

This is essential because TCP does not preserve application message boundaries.

For example, an HTTP request can arrive as:

```text
read #1:
GET /hea

read #2:
lth HTTP/1.1\r\nHost: localhost\r\n\r\n
```

The server must preserve the first part until the rest arrives.

---

# HTTP parsing

`NioHttpParser` currently parses:

- HTTP method
- Request target/path
- HTTP version
- Query parameters
- HTTP headers

The parser detects the end of the HTTP header section using:

```text
\r\n\r\n
```

If that sequence has not arrived yet, the parser returns `null` and the event loop compacts the buffer so the next read can continue the same request.

The current parser is intentionally simple and is not yet a complete HTTP/1.1 parser.

---

# NioHttpRequest

`NioHttpRequest` represents the parsed HTTP request.

It currently contains:

```text
method
path
version
headers
query parameters
body
```

The current routing implementation uses the HTTP method as a `String`, for example:

```text
GET
POST
PUT
DELETE
```

This keeps the NIO implementation independent from the original HTTP classes.

---

# HTTP routing

The NIO routing layer consists of:

```text
NioRouteManager
       │
       ▼
NioRouteKey
       │
       ▼
(method + path)
       │
       ▼
NioHttpEndpoint
```

Routes are registered using an HTTP method and exact path:

```java
routeManager.register(
        "GET",
        "/health",
        new NioHealthEndpoint()
);
```

A lookup uses the same method/path pair.

Currently the routing system uses exact matching. Dynamic path parameters and advanced routing are not implemented.

---

# HTTP handler

`NioHttpHandler` sits between the transport/event-loop layer and the application routing layer.

Its current flow is:

```text
NioHttpRequest
      │
      ▼
NioHttpHandler
      │
      ▼
NioRouteManager.find(method, path)
      │
      ├── endpoint found
      │       │
      │       ▼
      │   endpoint.execute()
      │
      └── endpoint not found
              │
              ▼
          404 response
```

This separation keeps parsing, routing, and socket management from being placed into one class.

---

# HTTP responses

`NioHttpResponse` currently represents:

- Status code
- Status message
- Response headers
- Response body

`NioResponseWriter` converts the response object into HTTP bytes stored in a `ByteBuffer`.

For example:

```text
HTTP/1.1 200 OK\r\n
Content-Type: text/plain\r\n
Content-Length: ...\r\n
\r\n
Server is Healthy
```

The response buffer is stored inside `NioConnection` and written through the non-blocking `SocketChannel`.

---

# Non-blocking writes

A major difference from the original blocking implementation is that the NIO server does not assume one call to `write()` will send the entire response.

The event loop does:

```java
channel.write(buffer);
```

If the buffer still has data:

```java
buffer.hasRemaining()
```

the remaining bytes stay in the buffer.

`OP_WRITE` remains enabled and the selector will notify the event loop when the channel can accept more outgoing data.

Once the buffer is empty:

```java
connection.setWriteBuffer(null);
```

and `OP_WRITE` is disabled.

This prevents the event loop from busy-looping on writable sockets.

---

# Current HTTP endpoints

The NIO implementation currently contains basic endpoints such as:

| Endpoint | Description |
| --- | --- |
| `GET /` | Returns a simple welcome response |
| `GET /health` | Returns the server health response |
| `GET /query?name=...` | Demonstrates query parameter parsing |

Example:

```powershell
curl.exe http://localhost:8080/
curl.exe http://localhost:8080/health
curl.exe "http://localhost:8080/query?name=Aarav"
```

---

# Blocking implementation

The original server implementation uses Java blocking I/O.

Its simplified architecture is:

```text
ServerSocket
     │
     │ accept()
     ▼
Socket
     │
     ▼
ClientConnection
     │
     ├── InputStream
     ├── OutputStream
     └── BufferStorage
             │
             ▼
     ConnectionExecutor
             │
             ▼
       HTTP/WebSocket
```

A cached thread pool is used so that accepted connections can be handled independently.

The blocking implementation supports more HTTP/WebSocket functionality than the current NIO implementation, including request body buffering and initial WebSocket frame utilities.

The two implementations are intentionally separate because they represent different I/O models.

---

# WebSocket support

Nova Server has the beginnings of WebSocket support in the original implementation.

The current WebSocket work includes:

- HTTP WebSocket upgrade handling.
- Opening-handshake validation.
- `Sec-WebSocket-Accept` generation.
- WebSocket frame extraction utilities.
- Parsing masked client payloads.
- Parsing extended payload lengths.

The conceptual upgrade path is:

```text
HTTP request
     │
     │ Upgrade: websocket
     ▼
WebSocket handshake
     │
     │ 101 Switching Protocols
     ▼
WebSocket connection
     │
     ▼
WebSocket frames
```

WebSocket message handling and frame writing are not complete yet.

---

# Performance testing

Nova Server is being benchmarked with [k6](https://k6.io/) to measure throughput, latency, and connection behavior under load.

A recent local NIO benchmark used:

```text
Virtual users: 100
Duration:      30 seconds
```

The result was approximately:

```text
Requests:       716,665
Throughput:     23,886 req/s
Average:        4.09 ms
Median:         3.88 ms
p90:            4.79 ms
p95:            5.35 ms
Failed:         70 requests
Failure rate:   ~0.01%
```

These numbers are a **local development benchmark**, not a production performance claim. Results depend heavily on CPU, operating system, JVM version, client configuration, network stack, benchmark configuration, and whether the client and server are running on the same machine.

Earlier testing with 1000 VUs showed substantially higher latency and connection-refusal failures. The server's accept path was then changed to repeatedly call `accept()` until no more pending connections were available. Under the 100-VU test this reduced connection failures significantly while keeping throughput and latency approximately the same.

The benchmark is primarily useful for comparing architectural changes within Nova Server.

---

# How to benchmark

A basic k6 test can look like:

```javascript
import http from 'k6/http';
import { check } from 'k6';

export const options = {
    vus: 100,
    duration: '30s',
};

export default function () {
    const response =
        http.get('http://localhost:8080/health');

    check(response, {
        'status is 200': (r) => r.status === 200,
        'body is correct':
            (r) => r.body === 'Server is Healthy',
    });
}
```

Run it with:

```powershell
k6 run test.js
```

Useful metrics include:

- `http_reqs` — total HTTP requests and request rate.
- `http_req_duration` — request latency.
- `p90`, `p95`, and `p99` — tail latency.
- `http_req_failed` — HTTP request failure rate.
- `iterations` — completed k6 iterations.
- `data_received` and `data_sent` — network volume.

The benchmark should be repeated after architectural changes rather than relying on a single run.

---

# Current limitations

The NIO implementation is still intentionally small. The following areas are not complete:

### HTTP

- Request bodies are not yet fully integrated into the NIO parser.
- Multiple complete HTTP requests buffered in a single read are not yet fully processed in one event-loop pass.
- HTTP keep-alive is not yet implemented correctly.
- Chunked transfer encoding is not implemented.
- HTTP request size limits are not implemented.
- Header limits are not implemented.
- URL decoding is not implemented.
- Header normalization is limited.
- Comprehensive malformed-request handling is not implemented.
- Full HTTP/1.1 semantics are not implemented.

### Connection management

- Graceful server shutdown is not implemented.
- Complete connection lifecycle/state management is still being developed.
- Idle connection timeouts are not yet part of the NIO design.
- Backpressure handling needs further work.

### WebSocket

- WebSocket message dispatch is incomplete.
- WebSocket frame writing is incomplete.
- Fragmentation handling is incomplete.
- Ping/pong handling is incomplete.
- Close frames and graceful WebSocket shutdown are incomplete.
- Complete protocol validation is incomplete.

### Production features

- TLS/HTTPS
- Authentication
- Access logging
- Structured logging
- Metrics
- Configuration management
- Automated integration tests
- Fuzz testing
- Production-grade error handling

---

# Roadmap

The NIO implementation is being developed incrementally.

## Phase 1 — Basic NIO HTTP server

- [x] `ServerSocketChannel`
- [x] `SocketChannel`
- [x] `Selector`
- [x] `SelectionKey`
- [x] Non-blocking accept
- [x] Non-blocking reads
- [x] Per-connection `ByteBuffer`
- [x] Basic HTTP parser
- [x] HTTP routing
- [x] HTTP response generation
- [x] Non-blocking response writes
- [x] Basic performance testing

## Phase 2 — Robust HTTP handling

- [ ] Multiple requests in one read
- [ ] Request body handling
- [ ] HTTP keep-alive
- [ ] Connection state machine
- [ ] Better malformed-request handling
- [ ] Request and header limits
- [ ] Backpressure
- [ ] Idle connection handling

## Phase 3 — Scalability

- [ ] Separate I/O and application processing
- [ ] Worker pool
- [ ] Application-level task queue
- [ ] Measure event-loop saturation
- [ ] Multiple event loops
- [ ] Connection distribution between event loops
- [ ] Compare architectures under k6 load

Target architecture:

```text
                    Acceptor
                       │
                       ▼
                Event Loop(s)
                 /     |     \
                /      |      \
               ▼       ▼       ▼
          Socket    Socket    Socket
               \      |      /
                \     |     /
                 ▼    ▼    ▼
              Application Queue
                       │
                       ▼
                  Worker Pool
                       │
                       ▼
                HTTP/WebSocket
```

The exact architecture will evolve based on benchmark results and implementation complexity.

## Phase 4 — WebSocket

- [ ] WebSocket connection state
- [ ] Frame parser
- [ ] Text frames
- [ ] Binary frames
- [ ] Ping/pong
- [ ] Close frames
- [ ] Frame writer
- [ ] Fragmentation
- [ ] Rooms/connections

## Phase 5 — Lower-level I/O experiments

- [ ] Study Linux `epoll`
- [ ] Compare Java NIO selector behavior with OS-level readiness notification
- [ ] Explore event-loop design based on CPU cores
- [ ] Benchmark different connection-dispatch strategies
- [ ] Profile using JFR

---

# Project structure

The project contains both the original implementation and the independent NIO implementation.

A simplified view is:

```text
src/
├── Main.java
│
├── server/
│   ├── WebSocketServer.java
│   ├── ClientConnection.java
│   └── ...
│
├── http/
│   ├── HttpRequest.java
│   ├── HttpResponse.java
│   ├── HttpHandler.java
│   ├── ...
│   └── endpoint/
│
├── websocket/
│   └── ...
│
└── NioServer/
    ├── NioServer.java
    ├── EventLoop.java
    ├── NioConnection.java
    │
    └── http/
        ├── NioHttpParser.java
        ├── NioHttpRequest.java
        ├── NioHttpResponse.java
        ├── NioHttpHandler.java
        ├── NioRouteManager.java
        ├── NioRouteKey.java
        ├── NioRouteConfiguration.java
        ├── NioResponseWriter.java
        ├── NioHttpEndpoint.java
        └── endpoint/
```

The exact structure may change as the project evolves.

---

# Requirements

- JDK 17 or newer.
- IntelliJ IDEA can be used directly.
- No Maven or Gradle dependency is required for the current project.
- k6 is useful for performance testing but is not required to run the server.

The project intentionally avoids external server frameworks and networking libraries.

---

# Running the server

## IntelliJ IDEA

1. Open the repository.
2. Ensure JDK 17+ is configured.
3. Ensure `src` is configured as a source root.
4. Run `Main`.

The NIO server listens on:

```text
http://localhost:8080
```

## PowerShell

From the repository root:

```powershell
javac -d out (Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object FullName)
java -cp out Main
```

`out/` is ignored by Git.

---

# Try the server

Start the server and use another terminal:

```powershell
curl.exe http://localhost:8080/
curl.exe http://localhost:8080/health
curl.exe "http://localhost:8080/query?name=Aarav"
curl.exe -i http://localhost:8080/not-found
```

Expected behavior includes:

```text
GET /health
    ↓
200 OK
Server is Healthy
```

and:

```text
GET /unknown
    ↓
404 Not Found
```

---

# Learning focus

Nova Server is also a practical study project for understanding:

- TCP connections
- Socket programming
- Blocking I/O
- Non-blocking I/O
- Java NIO
- Selectors
- Selection keys
- Readiness-based event loops
- ByteBuffer state transitions
- Partial reads
- Partial writes
- TCP stream semantics
- HTTP message framing
- HTTP parsing
- Routing
- Connection state
- WebSocket framing
- Thread pools
- Event-loop architecture
- Backpressure
- Performance profiling
- Load testing
- JFR profiling
- Linux epoll concepts

The implementation is intentionally kept close to the underlying APIs so that these concepts can be studied directly from the source.

---

# Development philosophy

Nova Server favors understanding over abstraction.

Instead of immediately introducing a framework or networking library, the project builds the major pieces explicitly:

```text
TCP
 ↓
Socket
 ↓
Bytes
 ↓
Buffer
 ↓
Protocol framing
 ↓
HTTP parsing
 ↓
Request object
 ↓
Routing
 ↓
Application logic
 ↓
Response object
 ↓
Protocol encoding
 ↓
Bytes
 ↓
TCP
```

The architecture is expected to change as new requirements expose limitations in the current design. Performance measurements and correctness are used to guide those changes.

---

# Status

Nova Server is an active learning project.

The **blocking HTTP implementation** and initial WebSocket infrastructure provide the original foundation. The **NIO implementation is now functional for basic HTTP request/response handling and is being developed toward a more scalable event-driven architecture**.

The next major areas of development are robust HTTP connection handling, multiple-request buffering, request bodies, worker-pool separation, multiple event loops, and WebSocket support.

---

## Repository

GitHub: https://github.com/03aarav/NovaServer
