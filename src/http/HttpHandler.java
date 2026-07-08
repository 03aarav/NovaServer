package http;

import context.ServerContext;
import http.endpoint.HttpEndpoint;
import http.router.RouteManager;
import server.ClientConnection;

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

        System.out.println("http request handling started");
        // Parse Request
        HttpRequest request =
                parser.parse(connection.getInputStream());

        System.out.println("http request parsed successfully");
        //System.out.println(request.getMethod() +" " + request.getPath()+" "+request.getQueryParam());

        if (request == null) {
            System.out.println("http request is null");
            return;
        }

        // Find Endpoint
        HttpEndpoint endpoint =
                routeManager.find(
                        request.getMethod(),
                        request.getPath()
                );

        HttpResponse response;



        // Execute Endpoint
        if (endpoint == null) {
            System.out.println("endpoint is null");
            response = build404Response();


        } else {

            response =
                    endpoint.execute(request, connection);

            System.out.println(response.getBody());

        }

        // Send Response
        responseWriter.write(
                response,
                connection.getOutputStream()
        );

    }

    private HttpResponse build404Response() {

        HttpResponse response = new HttpResponse();

        response.setStatusCode(404);

        response.setStatusMessage("Not Found");

        response.addHeader("Content-Type", "text/plain");

        response.setBody("404 Not Found");

        return response;

    }

}