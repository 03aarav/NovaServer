package NioServer.http.endpoint;

import NioServer.http.NioHttpEndpoint;
import NioServer.http.NioHttpRequest;
import NioServer.http.NioHttpResponse;

public class NioHealthEndpoint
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

        response.setBody(
                "Server is Healthy"
        );

        return response;
    }
}