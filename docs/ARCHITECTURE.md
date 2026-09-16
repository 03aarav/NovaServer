# Nova Server architecture guide

This guide describes the code as it exists today. It is aimed at a new contributor who wants to understand the execution path before changing it.

## System at a glance

```text
Main
  -> ServerContext + ServerConfiguration
  -> WebSocketServer (port 8080)
       -> accepts a Socket
       -> ClientConnection owns the socket streams and BufferStorage
       -> ConnectionExecutor worker
            -> extracts one complete HTTP request or WebSocket frame
            -> ProtocolDispatcher
                 HTTP state -> HttpHandler -> route endpoint -> HttpResponseWriter
                 WEBSOCKET state -> WebSocketHandler (currently empty)
```

The word "WebSocket" in `WebSocketServer` is slightly broader than its current role: it is the TCP listener for both ordinary HTTP and upgraded WebSocket connections.

## Startup and configuration

`Main.main` is the application entry point. It creates a `ServerContext`, passes it to `ServerConfiguration.configure()`, prints all routes, and starts `WebSocketServer` on the hard-coded port `8080`.

`ServerContext` is the small shared-object container. It creates and exposes:

- `RouteManager`, the HTTP route registry used by request handling.
- `ConnectionManager`, intended to track connections.

`RouteConfiguration` registers the built-in routes. To add an HTTP route, create an `HttpEndpoint` and register it in this class with its `HttpMethod` and exact path.

> Note: `WebSocketServer` creates its own `ConnectionManager`, rather than using the one in `ServerContext`. Consequently, the context manager is not currently the manager that receives accepted connections.

## Connection lifecycle

### 1. Accept and initialize

`WebSocketServer.start()` loops forever on `ServerSocket.accept()`. Every accepted `Socket` becomes a `ClientConnection`, which stores:

- the raw input stream and output stream;
- a `BufferStorage` for received-but-not-yet-consumed bytes;
- an `inputStream` that is replaced with a single complete extracted message for downstream parsers;
- a `ConnectionState`, initially `HTTP`.

The server registers the connection and submits it to `ConnectionExecutor`.

### 2. Buffer raw TCP reads

`ConnectionExecutor` uses a cached thread pool and runs one task per connection. Its loop reads up to 8,192 bytes at a time through `ClientConnection.readIncomingData()` and appends them to `BufferStorage`.

TCP does not preserve application-message boundaries. One read can hold part of a request, one request, or several requests/frames. This is why the executor repeatedly asks an extractor for exactly one complete message after every read.

### 3. Extract a complete message

The extractor is selected from the connection state:

| State | Extractor | Completion rule |
| --- | --- | --- |
| `HTTP` | `HttpMessageExtractor` | Finds `\r\n\r\n`, reads `Content-Length` if present, and waits until headers plus body are buffered. |
| `WEBSOCKET` | `WebSocketFrameExtractor` | Reads the WebSocket header, optional extended length and mask key, and waits until the entire frame is buffered. |
| `CLOSED` | none | Extraction stops. |

An extractor returns `null` for an incomplete message and leaves the buffer unchanged. For a complete message, it removes exactly those bytes with `BufferStorage.extract`, preserving bytes belonging to a following request or frame.

### 4. Dispatch the message

The executor wraps each extracted byte array in a `ByteArrayInputStream` via `ClientConnection.setCompleteMessage()`. `ProtocolDispatcher` then invokes the handler for the connection's state.

The dispatcher continues while the state is not `CLOSED`. During normal HTTP handling, `HttpHandler` either marks the connection `CLOSED` or changes it to `WEBSOCKET` after a successful upgrade. The latter causes the dispatcher to call the WebSocket handler immediately; that handler currently does no work.

## HTTP request and response path

`HttpParser` reads a complete extracted HTTP request and produces `HttpRequest`:

- Request method is converted to the `HttpMethod` enum (`GET`, `POST`, `PUT`, `DELETE`, or `PATCH`).
- The URL is split into an exact route path and a query string.
- Query pairs separated by `&` are stored as strings.
- Headers are stored in a `HashMap` with their original case.
- If a `Content-Length` header exists, the parser reads that many **characters** into the body.

`HttpHandler` looks up `(method, path)` in `RouteManager`. A matching `HttpEndpoint.execute(request, connection)` returns an `HttpResponse`; no match produces the built-in plain-text 404 response. `HttpResponseWriter` serializes the status line, headers, blank line, and optional body as UTF-8 bytes, then flushes the socket output.

Responses with a body receive a `Content-Length` header automatically when `HttpResponse.setBody` is called. Header iteration uses a `HashMap`, so wire header order is not fixed.

Unless an endpoint marks its response as a protocol upgrade, `HttpHandler` closes the logical connection state after the first response. The socket itself is not explicitly closed in this code.

## Built-in endpoints

| Location | Route | Behavior |
| --- | --- | --- |
| `HomeEndpoint` | `GET /` | Plain-text welcome message. |
| `HealthEndpoint` | `GET /health` | Plain-text health message. |
| `QueryEndpoint` | `GET /query` | Prints `name` and `age` query values; absent values appear as `null`. |
| `WebSocketUpgradeEndpoint` | `GET /ws` | Validates a WebSocket opening handshake and, if valid, returns `101 Switching Protocols`. |

Routes are exact: `/health/` is different from `/health`, and there are no path parameters or wildcards.

## WebSocket support

### Opening handshake

`WebSocketUpgradeEndpoint` checks that the request has:

- `Upgrade: websocket` (case-insensitive value);
- a `Connection` value containing `upgrade`;
- `Sec-WebSocket-Key`;
- `Sec-WebSocket-Version: 13`.

For a valid request, `WebSocketUtil.generateAcceptKey` appends the RFC 6455 GUID to the client key, calculates SHA-1, and Base64-encodes the result. The response includes `Upgrade`, `Connection`, and `Sec-WebSocket-Accept` headers and sets `protocolUpgrade = true`; `HttpHandler` then changes the state to `WEBSOCKET`.

### Frame utilities

`WebSocketFrameExtractor` identifies a complete frame without interpreting its payload. `FrameParser` validates RSV bits are zero, decodes the payload length, reads an optional mask, unmasks a masked payload, and returns `WebSocketFrame`. The frame model exposes helpers for text, binary, close, ping, and pong opcodes.

These utilities are not currently connected to `WebSocketHandler`, and the server does not send frames. A WebSocket connection can complete the handshake but cannot yet exchange application messages.

## Package reference

| Package | Responsibility |
| --- | --- |
| default package (`Main`) | Application bootstrap. |
| `config` | Registers routes during startup. |
| `context` | Holds shared registries. |
| `server` | Socket listener, connection model/state, buffering, and connection tracking. |
| `executor` | Per-connection read/extract/dispatch loop. |
| `extractor` | Converts a byte buffer into complete HTTP messages or WebSocket frames. |
| `protocol` | Chooses the handler based on connection state. |
| `http` | HTTP data model, parser, response writer, and request handler. |
| `http.router` | Exact method-and-path route lookup. |
| `http.endpoint` | Built-in endpoint implementations. |
| `websocket` | Handshake utility and frame parsing model; handler/writer extension points. |

## Safe extension points

### Add an HTTP endpoint

1. Create a class in `src/http/endpoint` implementing `HttpEndpoint`.
2. Build and return an `HttpResponse` in `execute`.
3. Register the endpoint in `RouteConfiguration` with a method and exact path.
4. Restart the server and exercise the route with `curl.exe`.

### Implement WebSocket behavior

The next logical implementation work is in `WebSocketHandler`:

1. Read the complete message from `ClientConnection`.
2. Parse it with `FrameParser`.
3. Handle text, close, ping, and pong opcodes.
4. Implement frame serialization in `FrameWriter` and write responses to the connection output stream.
5. Decide how fragmented messages, invalid frames, and connection closure should be handled.

## Current constraints and caveats

Documenting these limitations is important when using the project as a base:

- The port is fixed in `Main`; no environment or command-line configuration exists.
- There is no HTTP `OPTIONS`, `HEAD`, chunked transfer encoding, URL decoding, or robust malformed-request response path.
- Header lookup is case-sensitive after parsing, although HTTP header names are case-insensitive. The built-in WebSocket handshake therefore expects conventional header casing.
- `Content-Length` extraction is byte-based, while `HttpParser` reads the body as characters. Non-ASCII request bodies can therefore be interpreted inconsistently.
- `BufferStorage.append` copies the accumulated byte array each time. This is simple but not ideal for high-throughput workloads.
- The cached executor is unbounded and no socket read timeout is configured.
- Connections are recorded but not removed or explicitly closed on normal completion.
- The HTTP parser can throw for unsupported methods or malformed input; errors are printed and the connection state becomes closed rather than receiving a structured HTTP error response.
- The WebSocket extractor/parser accepts unmasked frames even though browser clients must mask client-to-server frames. It also does not enforce all control-frame and fragmentation rules.

## Recommended reading order for changes

For an HTTP change, read `RouteConfiguration`, `HttpEndpoint`, `HttpHandler`, and the relevant request/response classes. For byte-level or lifecycle changes, start with `ConnectionExecutor`, then the appropriate extractor and `ClientConnection`. For WebSocket work, read `WebSocketUpgradeEndpoint`, `WebSocketFrameExtractor`, `FrameParser`, and finally the empty `WebSocketHandler`/`FrameWriter` placeholders.
