package http.endpoint;

import http.HttpRequest;
import http.HttpResponse;
import server.ClientConnection;

public class QueryEndpoint implements HttpEndpoint {

    @Override
    public HttpResponse execute(HttpRequest request,
                                ClientConnection connection) {

        String name = request.getQueryParam("name");
        String age = request.getQueryParam("age");

        HttpResponse response = new HttpResponse();

        response.setStatusCode(200);
        response.setStatusMessage("OK");

        response.addHeader("Content-Type", "text/plain");

        StringBuilder body = new StringBuilder();

        body.append("Query Parameters\n");
        body.append("----------------\n");
        body.append("Name : ").append(name).append("\n");
        body.append("Age  : ").append(age).append("\n");

        response.setBody(body.toString());

        return response;
    }
}