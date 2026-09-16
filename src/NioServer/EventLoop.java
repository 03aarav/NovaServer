package NioServer;

import NioServer.http.NioHttpHandler;
import NioServer.http.NioHttpParser;
import NioServer.http.NioHttpRequest;
import NioServer.http.NioHttpResponse;
import NioServer.http.NioResponseWriter;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SelectionKey;
import java.nio.channels.Selector;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.util.Iterator;

public class EventLoop {

    private final Selector selector;
    private final ServerSocketChannel serverChannel;

    private final NioHttpParser httpParser;
    private final NioHttpHandler httpHandler;
    private final NioResponseWriter responseWriter;

    public EventLoop(
            Selector selector,
            ServerSocketChannel serverChannel,
            NioHttpHandler httpHandler) {

        this.selector = selector;
        this.serverChannel = serverChannel;
        this.httpParser = new NioHttpParser();
        this.httpHandler = httpHandler;
        this.responseWriter = new NioResponseWriter();
    }

    public void run() throws IOException {

        while (true) {

            selector.select();

            Iterator<SelectionKey> iterator =
                    selector.selectedKeys().iterator();

            while (iterator.hasNext()) {

                SelectionKey key = iterator.next();

                iterator.remove();

                if (!key.isValid()) {
                    continue;
                }

                if (key.isAcceptable()) {
                    handleAccept();
                    continue;
                }

                if (key.isReadable()) {
                    handleRead(key);
                }

                if (key.isValid() && key.isWritable()) {
                    handleWrite(key);
                }
            }
        }
    }

    private void handleAccept() throws IOException {

        while (true) {

            SocketChannel client =
                    serverChannel.accept();

            if (client == null) {
                return;
            }

            client.configureBlocking(false);

            NioConnection connection =
                    new NioConnection(client);

            client.register(
                    selector,
                    SelectionKey.OP_READ,
                    connection
            );

            System.out.println(
                    "Client connected: "
                            + client.getRemoteAddress()
            );
        }
    }

    private void handleRead(
            SelectionKey key)
            throws IOException {

        NioConnection connection =
                (NioConnection) key.attachment();

        SocketChannel channel =
                connection.getChannel();

        ByteBuffer buffer =
                connection.getReadBuffer();

        int bytesRead =
                channel.read(buffer);

        if (bytesRead == -1) {

            System.out.println(
                    "Client disconnected: "
                            + channel.getRemoteAddress()
            );

            connection.close();
            key.cancel();

            return;
        }

        if (bytesRead == 0) {
            return;
        }

        buffer.flip();

        NioHttpRequest request =
                httpParser.parse(buffer);

        if (request == null) {

            buffer.compact();

            return;
        }

        System.out.println("HTTP Request:");

        System.out.println(
                "Method: "
                        + request.getMethod()
        );

        System.out.println(
                "Path: "
                        + request.getPath()
        );

        System.out.println(
                "Version: "
                        + request.getVersion()
        );

        NioHttpResponse response =
                httpHandler.handle(request);

        ByteBuffer responseBuffer =
                responseWriter.encode(response);

        connection.setWriteBuffer(responseBuffer);

        key.interestOps(
                key.interestOps()
                        | SelectionKey.OP_WRITE
        );

        buffer.compact();
    }

    private void handleWrite(
            SelectionKey key)
            throws IOException {

        NioConnection connection =
                (NioConnection) key.attachment();

        SocketChannel channel =
                connection.getChannel();

        ByteBuffer buffer =
                connection.getWriteBuffer();

        if (buffer == null) {

            disableWriteInterest(key);

            return;
        }

        channel.write(buffer);

        if (!buffer.hasRemaining()) {

            connection.setWriteBuffer(null);

            disableWriteInterest(key);
        }
    }

    private void disableWriteInterest(
            SelectionKey key) {

        key.interestOps(
                key.interestOps()
                        & ~SelectionKey.OP_WRITE
        );
    }
}