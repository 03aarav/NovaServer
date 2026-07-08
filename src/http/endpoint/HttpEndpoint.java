package http.endpoint;

import http.HttpRequest;
import http.HttpResponse;
import server.ClientConnection;

public interface HttpEndpoint {

    HttpResponse execute(HttpRequest request,
                        ClientConnection connection);

}