package config;

import context.ServerContext;
import http.router.RouteManager;

public class ServerConfiguration {

    private final RouteConfiguration routeConfiguration;
    private final RouteManager routeManager;

    public ServerConfiguration(ServerContext serverContext) {

        this.routeConfiguration = new RouteConfiguration();
        this.routeManager= serverContext.getRouteManager();

    }

    public void configure() {
        routeConfiguration.configure(routeManager);

    }



}