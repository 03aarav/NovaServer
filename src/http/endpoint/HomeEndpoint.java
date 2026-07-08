package http.endpoint;

import http.HttpRequest;
import http.HttpResponse;
import server.ClientConnection;

public class HomeEndpoint implements HttpEndpoint {

    @Override
    public HttpResponse execute(HttpRequest request,
                                ClientConnection connection) {



        HttpResponse response = new HttpResponse();

        response.setStatusCode(200);
        response.setStatusMessage("OK");

        response.addHeader("Content-Type", "text/plain");

        response.setBody("Welcome to My Custom HTTP Server");

        return response;
    }
}