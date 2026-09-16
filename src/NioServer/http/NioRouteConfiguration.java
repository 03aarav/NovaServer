package NioServer.http;

import NioServer.http.endpoint.NioHealthEndpoint;
import NioServer.http.endpoint.NioHomeEndpoint;
import NioServer.http.endpoint.NioQueryEndpoint;

public class NioRouteConfiguration {

    public void configure(
            NioRouteManager routeManager) {

        registerHome(routeManager);

        registerHealth(routeManager);

        registerQuery(routeManager);
    }

    private void registerHome(
            NioRouteManager routeManager) {

        routeManager.register(
                "GET",
                "/",
                new NioHomeEndpoint()
        );
    }

    private void registerHealth(
            NioRouteManager routeManager) {

        routeManager.register(
                "GET",
                "/health",
                new NioHealthEndpoint()
        );
    }

    private void registerQuery(
            NioRouteManager routeManager) {

        routeManager.register(
                "GET",
                "/query",
                new NioQueryEndpoint()
        );
    }
}