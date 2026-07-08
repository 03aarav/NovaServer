package http.endpoint;

import http.endpoint.HttpEndpoint;
import http.HttpRequest;
import http.HttpResponse;
import server.ClientConnection;

public class WebSocketUpgradeEndpoint implements HttpEndpoint {

    @Override
    public HttpResponse execute(HttpRequest request,
                                ClientConnection connection) {

        HttpResponse response = new HttpResponse();

        response.setStatusCode(501);
        response.setStatusMessage("Not Implemented");

        response.addHeader("Content-Type", "text/plain");

        response.setBody("WebSocket Upgrade Not Implemented Yet");

        return response;
    }
}