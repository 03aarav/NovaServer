package context;

import server.ConnectionManager;

import http.router.RouteManager;

public class ServerContext {

    // HTTP

    private final RouteManager routeManager;

    // Connection

    private final ConnectionManager connectionManager;



    public ServerContext() {

        this.routeManager = new RouteManager();

        this.connectionManager = new ConnectionManager();



    }

    public RouteManager getRouteManager() {
        return routeManager;
    }

    public ConnectionManager getConnectionManager() {
        return connectionManager;
    }



}