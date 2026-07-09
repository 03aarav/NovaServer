package http;

import context.ServerContext;
import http.endpoint.HttpEndpoint;
import http.router.RouteManager;
import server.ClientConnection;
import server.ConnectionState;

public class HttpHandler {

    private final ClientConnection connection;

    private final HttpParser parser;

    private final RouteManager routeManager;

    private final HttpResponseWriter responseWriter;

    public HttpHandler(ClientConnection connection,
                       ServerContext context) {

        this.connection = connection;
        this.parser = new HttpParser();
        this.routeManager = context.getRouteManager();
        this.responseWriter = new HttpResponseWriter();

    }

    public void handle() throws Exception {

        System.out.println("HTTP request handling started");

        HttpRequest request =
                parser.parse(connection.getInputStream());

        if (request == null) {

            System.out.println("Client disconnected.");

            connection.setState(ConnectionState.CLOSED);

            return;

        }

        System.out.println("HTTP request parsed successfully");
        System.out.println(request.getMethod() + " " + request.getPath());

        HttpEndpoint endpoint =
                routeManager.find(
                        request.getMethod(),
                        request.getPath()
                );

        HttpResponse response;

        if (endpoint == null) {

            System.out.println("Endpoint not found.");

            response = build404Response();

        } else {

            response =
                    endpoint.execute(
                            request,
                            connection
                    );

        }

        System.out.println("Status : " + response.getStatusCode());

        response.getHeaders().forEach((k,v)->
                System.out.println(k + " : " + v));

        responseWriter.write(
                response,
                connection.getOutputStream()
        );

        if (response.isProtocolUpgrade()) {

            connection.setState(ConnectionState.WEBSOCKET);

            System.out.println("Connection upgraded to WebSocket.");

        } else {

            // For now our HTTP server handles one request per connection.
            // Later we can implement HTTP Keep-Alive if we want.
            connection.setState(ConnectionState.CLOSED);

        }

    }

    private HttpResponse build404Response() {

        HttpResponse response = new HttpResponse();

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