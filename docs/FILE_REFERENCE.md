# Source-file reference

This is the file-by-file companion to the architecture guide. It covers every Java source file in `src` and describes its present behavior, not intended future behavior.

## Application bootstrap

### `src/Main.java`

The executable entry point. It creates the shared `ServerContext`, invokes `ServerConfiguration.configure()` to register routes, prints the registered routes, creates a `WebSocketServer` on port `8080`, and starts its blocking accept loop. The port is hard-coded here.

## Configuration

### `src/config/ServerConfiguration.java`

Small startup coordinator. Its constructor obtains the shared `RouteManager` from `ServerContext` and creates a `RouteConfiguration`. Calling `configure()` delegates route registration to that configuration object.

### `src/config/RouteConfiguration.java`

Defines the server's built-in API. `configure()` registers these exact routes in the supplied `RouteManager`:

| Method | Path | Endpoint |
| --- | --- | --- |
| `GET` | `/` | `HomeEndpoint` |
| `GET` | `/health` | `HealthEndpoint` |
| `GET` | `/ws` | `WebSocketUpgradeEndpoint` |
| `GET` | `/query` | `QueryEndpoint` |

The private registration methods only keep this setup organized. Add a new route here after implementing a new endpoint.

## Shared context

### `src/context/ServerContext.java`

Creates two shared registries: a `RouteManager` and a `ConnectionManager`. It exposes each through a getter. HTTP request handling uses the shared route manager. Although the context also owns a connection manager, the active server currently creates and uses a separate manager of its own.

## Server and connection model

### `src/server/WebSocketServer.java`

The TCP listener. It opens a `ServerSocket` on the supplied port, accepts sockets forever, wraps each socket in a `ClientConnection`, registers it, and passes it to `ConnectionExecutor`. It is named for WebSocket support but accepts normal HTTP connections first as well. It catches `IOException` at the outer level and prints the stack trace.

### `src/server/ClientConnection.java`

Represents one accepted TCP connection. It owns the raw socket input/output streams, a `BufferStorage`, and the current protocol state. `readIncomingData()` reads up to 8,192 bytes from the raw socket and appends those bytes to the buffer. Once an extractor has found one complete protocol message, `setCompleteMessage()` exposes just that message as a new `ByteArrayInputStream` for the HTTP parser or future WebSocket code. This separation prevents downstream parsing from consuming bytes that belong to the next message.

### `src/server/BufferStorage.java`

A synchronized byte buffer used to bridge arbitrary TCP reads and complete application messages. `append()` adds bytes; `get()` and `getAll()` inspect bytes without consuming them; `extract(length)` returns and removes the first requested bytes. `size()`, `clear()`, and `isEmpty()` provide basic state checks. It copies arrays when appending and extracting, which favors clarity over throughput.

### `src/server/ConnectionState.java`

The protocol-state enum for a `ClientConnection`:

- `HTTP`: incoming data is expected to be an HTTP request.
- `WEBSOCKET`: incoming data is expected to be a WebSocket frame after a successful handshake.
- `CLOSED`: dispatching and extraction should stop.

### `src/server/ConnectionManager.java`

Maintains an in-memory `List<ClientConnection>`. `register()` adds a connection and logs the count; `remove()` removes one. It does not currently expose the list, synchronize access, or automatically remove/close completed connections. `WebSocketServer` owns the instance that actually receives registrations.

## Execution and protocol dispatch

### `src/executor/ConnectionExecutor.java`

Runs the per-connection processing loop on a cached thread-pool worker. It repeatedly reads raw socket bytes, chooses an extractor according to the connection state, and extracts all complete messages that are already buffered. Every complete message is placed in the connection's message input stream and dispatched through a fresh `ProtocolDispatcher`. The loop preserves partial messages in `BufferStorage` until more TCP data arrives. An exception is printed; this class does not explicitly close the socket or remove the connection afterward.

### `src/protocol/ProtocolDispatcher.java`

Chooses the handler for the connection's current state. It constructs an `HttpHandler` and a `WebSocketHandler` for the connection, then loops until state becomes `CLOSED`:

- `HTTP` calls `HttpHandler.handle()`.
- `WEBSOCKET` calls `WebSocketHandler.handle()`.
- `CLOSED` returns.

If a handler throws, the dispatcher logs the error and changes the connection to `CLOSED`.

## Message extraction

### `src/extractor/MessageExtractor.java`

Common interface for message-boundary detection. `tryExtract(BufferStorage)` returns a newly extracted byte array when a full message is available, or `null` while more bytes are needed. Implementations must leave incomplete bytes in the buffer.

### `src/extractor/HttpMessageExtractor.java`

Finds complete HTTP requests in buffered bytes. It searches for the header terminator `\r\n\r\n`, decodes the header region with ISO-8859-1 to locate `Content-Length` case-insensitively, and waits until the full declared body is also available. It then removes and returns exactly that request from `BufferStorage`. Requests without `Content-Length` end after headers. It does not support chunked transfer encoding or impose a practical upper limit before all bytes have been buffered, apart from rejecting a total length above `Integer.MAX_VALUE`.

### `src/extractor/WebSocketFrameExtractor.java`

Finds complete WebSocket frames in buffered bytes without decoding their payload. It reads the base two-byte header, supports both extended-length forms, includes the four-byte mask key when the mask bit is set, and waits until the complete frame is present. It extracts exactly one frame and preserves following frames. Protocol validation belongs mostly to `FrameParser`, so this class does not reject unmasked client frames or invalid control frames.

## HTTP core

### `src/http/HttpMethod.java`

Defines the only request methods this parser recognizes: `GET`, `POST`, `PUT`, `DELETE`, and `PATCH`. Because `HttpParser` uses `HttpMethod.valueOf`, any other method causes parsing to fail rather than yielding a 405 response.

### `src/http/HttpRequest.java`

Mutable request data object produced by `HttpParser`. It stores method, path, HTTP version, body, headers, and query parameters. Headers and query values use `HashMap`, so duplicate values overwrite previous entries. Header names are stored exactly as parsed; lookups are therefore case-sensitive.

### `src/http/HttpResponse.java`

Mutable response data object consumed by `HttpResponseWriter`. It holds status code/message, headers, an optional body, and a `protocolUpgrade` flag. Calling `setBody()` also calculates a UTF-8 `Content-Length` header. The upgrade flag is internal server control information: it tells `HttpHandler` to switch the connection state to WebSocket after writing the response.

### `src/http/HttpParser.java`

Parses one already-complete HTTP message from an input stream. It reads the request line, separates a query string from the path, reads headers up to the blank line, and reads a body if it sees `Content-Length`. Query strings are split on `&` and `=` but are not URL-decoded. Body length is read as characters using a default-charset `InputStreamReader`, whereas extraction counts network bytes; this can matter for non-ASCII content.

### `src/http/HttpResponseWriter.java`

Converts an `HttpResponse` into wire-format HTTP/1.1 text. It writes the status line, every header, a blank line, and an optional body, encodes the result as UTF-8, writes it to the socket output stream, and flushes. It does not add default headers or close the stream.

### `src/http/HttpHandler.java`

Handles one complete HTTP request. It parses the connection's extracted message, finds an endpoint using the route manager, executes the endpoint or builds a plain-text 404 response, then writes the result. A response marked as a protocol upgrade switches the connection state to `WEBSOCKET`; every other response sets it to `CLOSED`, implementing one HTTP request per connection at the state-machine level.

## HTTP routing

### `src/http/router/RouteKey.java`

Immutable map key combining an `HttpMethod` and a path. Its `equals()` and `hashCode()` make two keys equal only when both method and path are equal. `RouteManager` uses it for exact route lookups.

### `src/http/router/RouteManager.java`

In-memory registry mapping `RouteKey` values to `HttpEndpoint` implementations. `register()` adds or replaces a route, `unregister()` removes one, `find()` retrieves an endpoint, and `contains()` tests for its existence. `printRoutes()` logs the current registry at startup. It has no route patterns, path variables, middleware, or synchronization.

## HTTP endpoints

### `src/http/endpoint/HttpEndpoint.java`

The endpoint contract. Any route handler implements `execute(HttpRequest, ClientConnection)` and returns an `HttpResponse`. The connection parameter allows endpoints to participate in connection-level behavior when needed, although the simple built-in endpoints do not use it.

### `src/http/endpoint/HomeEndpoint.java`

Implements `GET /`. It returns a `200 OK` plain-text response with `Welcome to My Custom HTTP Server`.

### `src/http/endpoint/HealthEndpoint.java`

Implements `GET /health`. It returns a `200 OK` plain-text response with `Server is Healthy`.

### `src/http/endpoint/QueryEndpoint.java`

Implements `GET /query`. It reads query parameters named `name` and `age` from `HttpRequest` and returns a plain-text response listing them. Missing values are shown as Java's `null` text.

### `src/http/endpoint/WebSocketUpgradeEndpoint.java`

Implements `GET /ws`, the WebSocket opening handshake. It validates the `Upgrade`, `Connection`, `Sec-WebSocket-Key`, and `Sec-WebSocket-Version` headers. If valid, it generates the accept key, returns `101 Switching Protocols`, adds the required WebSocket response headers, and sets `protocolUpgrade` to true. Invalid handshakes return a `400 Bad Request` plain-text error that identifies the failed check. This file only establishes the protocol upgrade; it does not handle messages after it.

## WebSocket utilities and placeholders

### `src/websocket/WebSocketUtil.java`

Contains the handshake cryptography. `generateAcceptKey(clientKey)` appends the RFC 6455 fixed GUID, SHA-1 hashes the combined string as UTF-8, and Base64-encodes the hash. This is the `Sec-WebSocket-Accept` value required by a WebSocket opening handshake.

### `src/websocket/WebSocketFrame.java`

Immutable decoded-frame model. It stores the final-frame flag, opcode, mask flag, and payload. The helper methods classify opcode values as text, binary, close, ping, or pong; `getTextPayload()` decodes the payload as UTF-8.

### `src/websocket/FrameParser.java`

Parses a complete frame byte array into `WebSocketFrame`. It validates that RSV bits are zero, decodes normal and extended lengths, reads an optional mask key, copies the payload, and unmasks it when needed. It rejects data that is structurally incomplete or a payload longer than Java's `int` range. It does not yet enforce every RFC 6455 rule, such as masking requirements for client frames, fragmentation sequencing, or control-frame constraints.

### `src/websocket/WebSocketHandler.java`

The intended post-upgrade WebSocket message handler. Its static `handle()` method is currently empty, so extracted frames are not parsed, logged, echoed, or answered. `ProtocolDispatcher` still invokes it when a connection is in the `WEBSOCKET` state.

### `src/websocket/FrameWriter.java`

An empty placeholder for future server-to-client WebSocket frame serialization. No code currently writes WebSocket frames.

## Related non-source project files

### `README.md`

The project entry document: purpose, setup, commands, routes, and links to the detailed documentation.

### `docs/ARCHITECTURE.md`

Explains end-to-end startup, request processing, state transitions, extension points, and project limitations.

### `myServer.iml` and `.idea/`

IntelliJ IDEA project metadata. These files configure the local IDE experience; they do not participate in server runtime behavior.

### `.gitignore`

Excludes generated IDE/build files such as `out/` from version control.
