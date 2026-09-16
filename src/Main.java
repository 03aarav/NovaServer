import NioServer.NioServer;

import java.io.IOException;


public class Main {

    public static void main(String[] args) throws IOException {

//        ServerContext serverContext = new ServerContext();
//        ServerConfiguration serverConfiguration = new ServerConfiguration(serverContext);
//        serverConfiguration.configure();
//
//        serverContext.getRouteManager().printRoutes();
//        WebSocketServer server = new WebSocketServer(8080,serverContext);
//        server.start();

        NioServer server = new NioServer(8080);
        server.start();
    }
}