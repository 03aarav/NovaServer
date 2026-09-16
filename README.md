# Nova Server

Nova Server is a small, dependency-free Java implementation of an HTTP/1.1 server with the beginnings of WebSocket support. It is intentionally built close to TCP: the project accepts sockets, buffers bytes, identifies complete protocol messages, parses them, routes HTTP requests, and can negotiate a WebSocket upgrade.

This is a learning-oriented server rather than a production-ready web server. Its value is that the HTTP and WebSocket building blocks are visible in the source instead of hidden behind a framework.

## What is implemented

- A TCP server listening on port `8080`.
- One worker task per accepted connection, using a cached thread pool.
- HTTP request buffering, including `Content-Length` bodies that arrive across multiple reads.
- Parsing of request line, headers, path, query parameters, and request body.
- Exact-match routing by HTTP method and path.
- Plain-text HTTP responses and a 404 response for unknown routes.
- WebSocket opening-handshake validation and `Sec-WebSocket-Accept` generation.
- WebSocket frame extraction and parsing utilities, including masked client payloads and extended payload lengths.

## What is not implemented yet

- Handling or responding to WebSocket messages. `WebSocketHandler.handle()` is empty.
- Writing WebSocket frames. `FrameWriter` is an empty placeholder.
- HTTP keep-alive: ordinary HTTP connections are closed after one response.
- Graceful connection cleanup, server shutdown, TLS/HTTPS, request limits, structured logging, and automated tests.
- Full HTTP/WebSocket protocol validation (for example, header normalization, URL decoding, fragmentation handling, and enforcement that client WebSocket frames are masked).

## Quick start

### Requirements

- JDK 17 or newer. The project uses Java switch expressions.
- IntelliJ IDEA is already configured for the project, but no Maven or Gradle build is required.

### Run from IntelliJ IDEA

1. Open the project folder.
2. Ensure the project SDK is JDK 17+ and `src` is a source root.
3. Run `Main`.

The console prints the registered routes and then starts listening on `http://localhost:8080`.

### Run from PowerShell

From the repository root:

```powershell
javac -d out (Get-ChildItem -Path src -Recurse -Filter *.java | ForEach-Object FullName)
java -cp out Main
```

`out/` is ignored by Git.

## Try the HTTP API

In a second terminal:

```powershell
curl.exe http://localhost:8080/
curl.exe http://localhost:8080/health
curl.exe "http://localhost:8080/query?name=Ada&age=36"
curl.exe -i http://localhost:8080/not-found
```

| Request | Result |
| --- | --- |
| `GET /` | `200 OK` with `Welcome to My Custom HTTP Server` |
| `GET /health` | `200 OK` with `Server is Healthy` |
| `GET /query?name=...&age=...` | `200 OK` echoing the two query values |
| `GET /ws` with a valid WebSocket handshake | `101 Switching Protocols` |
| Any unregistered method/path | `404 Not Found` |

## Where to start reading

1. [`src/Main.java`](src/Main.java) creates shared state, registers routes, and starts the server.
2. [`src/server/WebSocketServer.java`](src/server/WebSocketServer.java) accepts TCP sockets.
3. [`src/executor/ConnectionExecutor.java`](src/executor/ConnectionExecutor.java) turns incoming bytes into complete HTTP messages or WebSocket frames.
4. [`src/protocol/ProtocolDispatcher.java`](src/protocol/ProtocolDispatcher.java) selects the HTTP or WebSocket path according to the connection state.
5. [`src/http/HttpHandler.java`](src/http/HttpHandler.java) parses, routes, and writes an HTTP response.

For the full architecture, lifecycle walkthrough, component reference, and extension guide, read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). For a plain-English explanation of every Java source file, read [docs/FILE_REFERENCE.md](docs/FILE_REFERENCE.md).
