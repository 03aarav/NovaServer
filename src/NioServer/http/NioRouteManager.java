package NioServer.http;
import java.util.HashMap;
import java.util.Map;

public class NioRouteManager {

    private final Map<NioRouteKey, NioHttpEndpoint> routes;

    public NioRouteManager() {
        this.routes = new HashMap<>();
    }

    public void register(
            String method,
            String path,
            NioHttpEndpoint endpoint) {

        NioRouteKey key =
                new NioRouteKey(method, path);

        routes.put(key, endpoint);
    }

    public void unregister(
            String method,
            String path) {

        NioRouteKey key =
                new NioRouteKey(method, path);

        routes.remove(key);
    }

    public NioHttpEndpoint find(
            String method,
            String path) {

        NioRouteKey key =
                new NioRouteKey(method, path);

        return routes.get(key);
    }

    public boolean contains(
            String method,
            String path) {

        NioRouteKey key =
                new NioRouteKey(method, path);

        return routes.containsKey(key);
    }

    public void printRoutes() {

        System.out.println(
                "\n========== NIO Routes =========="
        );

        for (
                Map.Entry<NioRouteKey, NioHttpEndpoint> entry
                : routes.entrySet()
        ) {

            NioRouteKey key = entry.getKey();

            NioHttpEndpoint endpoint =
                    entry.getValue();

            System.out.println(
                    key.getMethod()
                            + " "
                            + key.getPath()
                            + " -> "
                            + endpoint
                            .getClass()
                            .getSimpleName()
            );
        }

        System.out.println(
                "================================"
        );
    }
}
