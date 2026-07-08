import config.ServerConfiguration;
import context.ServerContext;

import http.router.RouteManager;
import server.WebSocketServer;


public class Main {

    public static void main(String[] args) {

        ServerContext serverContext = new ServerContext();
        ServerConfiguration serverConfiguration = new ServerConfiguration(serverContext);
        serverConfiguration.configure();

        serverContext.getRouteManager().printRoutes();
        WebSocketServer server = new WebSocketServer(8080,serverContext);
        server.start();
    }
}