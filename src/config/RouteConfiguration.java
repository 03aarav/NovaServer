package config;

import http.HttpMethod;
import http.endpoint.HealthEndpoint;
import http.endpoint.HomeEndpoint;
import http.endpoint.QueryEndpoint;
import http.endpoint.WebSocketUpgradeEndpoint;
import http.router.RouteManager;

public class RouteConfiguration {

    public void configure(RouteManager routeManager) {

        registerHome(routeManager);

        registerHealth(routeManager);

        registerWebSocket(routeManager);

        registerQuery(routeManager);

    }

    private void registerHome(RouteManager routeManager) {

        routeManager.register(
                HttpMethod.GET,
                "/",
                new HomeEndpoint()
        );

    }

    private void registerHealth(RouteManager routeManager) {

        routeManager.register(
                HttpMethod.GET,
                "/health",
                new HealthEndpoint()
        );

    }

    private void registerWebSocket(RouteManager routeManager) {

        routeManager.register(
                HttpMethod.GET,
                "/ws",
                new WebSocketUpgradeEndpoint()
        );

    }


    private void registerQuery(RouteManager routeManager) {
        routeManager.register(
                HttpMethod.GET,
                "/query",
                new QueryEndpoint()
        );
    }

}