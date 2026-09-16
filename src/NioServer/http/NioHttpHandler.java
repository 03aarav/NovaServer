package NioServer.http;

public class NioHttpHandler {

    private final NioRouteManager routeManager;

    public NioHttpHandler(
            NioRouteManager routeManager) {

        this.routeManager = routeManager;
    }

    public NioHttpResponse handle(
            NioHttpRequest request) {

        NioHttpEndpoint endpoint =
                routeManager.find(
                        request.getMethod(),
                        request.getPath()
                );

        if (endpoint == null) {
            return build404Response();
        }

        return endpoint.execute(request);
    }

    private NioHttpResponse build404Response() {

        NioHttpResponse response =
                new NioHttpResponse();

        response.setStatusCode(404);
        response.setStatusMessage("Not Found");

        response.addHeader(
                "Content-Type",
                "text/plain"
        );

        response.setBody("404 Not Found");

        return response;
    }
}