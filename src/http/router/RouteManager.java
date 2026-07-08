package http.router;

import http.HttpMethod;
import http.endpoint.HttpEndpoint;

import java.util.HashMap;
import java.util.Map;

public class RouteManager {

    private final Map<RouteKey, HttpEndpoint> routes;

    public RouteManager() {

        routes = new HashMap<>();

    }

    public void register(HttpMethod method,
                         String path,
                         HttpEndpoint endpoint) {

        RouteKey key =
                new RouteKey(method, path);

        routes.put(key, endpoint);

    }

    public void unregister(HttpMethod method,
                           String path) {

        RouteKey key =
                new RouteKey(method, path);

        routes.remove(key);

    }

    public HttpEndpoint find(HttpMethod method,
                             String path) {

        RouteKey key =
                new RouteKey(method, path);

        return routes.get(key);

    }

    public boolean contains(HttpMethod method,
                            String path) {

        RouteKey key =
                new RouteKey(method, path);

        return routes.containsKey(key);

    }

    public void printRoutes() {

        System.out.println("\n========== Registered Routes ==========");

        if (routes.isEmpty()) {

            System.out.println("No routes registered.");

            return;

        }

        for (Map.Entry<RouteKey, HttpEndpoint> entry : routes.entrySet()) {

            RouteKey key = entry.getKey();

            HttpEndpoint endpoint = entry.getValue();

            System.out.println(
                    key.getMethod() +
                            " " +
                            key.getPath() +
                            " -> " +
                            endpoint.getClass().getSimpleName()
            );

        }

        System.out.println("=======================================\n");

    }

}