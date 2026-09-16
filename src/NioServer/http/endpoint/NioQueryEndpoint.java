package NioServer.http.endpoint;

import NioServer.http.NioHttpEndpoint;
import NioServer.http.NioHttpRequest;
import NioServer.http.NioHttpResponse;

public class NioQueryEndpoint
        implements NioHttpEndpoint {

    @Override
    public NioHttpResponse execute(
            NioHttpRequest request) {

        NioHttpResponse response =
                new NioHttpResponse();

        response.setStatusCode(200);
        response.setStatusMessage("OK");

        response.addHeader(
                "Content-Type",
                "text/plain"
        );

        String name =
                request.getQueryParam("name");

        if (name == null) {
            response.setBody(
                    "No name provided"
            );
        } else {
            response.setBody(
                    "Hello " + name
            );
        }

        return response;
    }
}