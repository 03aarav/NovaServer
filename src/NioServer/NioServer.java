package NioServer;

import NioServer.http.NioHttpHandler;
import NioServer.http.NioRouteConfiguration;
import NioServer.http.NioRouteManager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.Selector;
import java.nio.channels.SelectionKey;

public class NioServer {

    private final int port;

    public NioServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {

        /*
         * Create the selector.
         */
        Selector selector =
                Selector.open();

        /*
         * Create the listening TCP socket.
         */
        ServerSocketChannel serverChannel =
                ServerSocketChannel.open();

        /*
         * The listening channel must be
         * non-blocking for Selector usage.
         */
        serverChannel.configureBlocking(false);

        /*
         * Bind the server socket to the port.
         */
        serverChannel.bind(
                new InetSocketAddress(port)
        );

        /*
         * Tell the selector:
         *
         * "Notify me when this server channel
         * has a connection that can be accepted."
         */
        serverChannel.register(
                selector,
                SelectionKey.OP_ACCEPT
        );

        /*
         * -------------------------------
         * NIO HTTP APPLICATION LAYER
         * -------------------------------
         */

        NioRouteManager routeManager =
                new NioRouteManager();

        NioRouteConfiguration routeConfiguration =
                new NioRouteConfiguration();

        routeConfiguration.configure(
                routeManager
        );

        routeManager.printRoutes();

        NioHttpHandler httpHandler =
                new NioHttpHandler(
                        routeManager
                );

        /*
         * -------------------------------
         * EVENT LOOP
         * -------------------------------
         */

        EventLoop eventLoop =
                new EventLoop(
                        selector,
                        serverChannel,
                        httpHandler
                );

        System.out.println(
                "NIO server listening on port "
                        + port
        );

        /*
         * EventLoop now owns the continuous
         * selector processing.
         */
        eventLoop.run();
    }
}