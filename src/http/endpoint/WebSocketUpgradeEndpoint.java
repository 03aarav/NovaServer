package http.endpoint;

import http.HttpRequest;
import http.HttpResponse;
import server.ClientConnection;
import websocket.WebSocketUtil;

public class WebSocketUpgradeEndpoint implements HttpEndpoint {

    @Override
    public HttpResponse execute(HttpRequest request,
                                ClientConnection connection) {

        HttpResponse response = new HttpResponse();

        // Validate Upgrade Header
        String upgrade =
                request.getHeader("Upgrade");

        if (upgrade == null ||
                !upgrade.equalsIgnoreCase("websocket")) {

            return badRequest("Missing Upgrade Header");

        }

        // Validate Connection Header
        String connectionHeader =
                request.getHeader("Connection");

        if (connectionHeader == null ||
                !connectionHeader.toLowerCase().contains("upgrade")) {

            return badRequest("Invalid Connection Header");

        }

        // Validate WebSocket Key
        String clientKey =
                request.getHeader("Sec-WebSocket-Key");

        if (clientKey == null) {

            return badRequest("Missing Sec-WebSocket-Key");

        }

        // Validate Version
        String version =
                request.getHeader("Sec-WebSocket-Version");

        if (version == null ||
                !version.equals("13")) {

            return badRequest("Unsupported WebSocket Version");

        }

        // Generate Accept Key
        String acceptKey =
                WebSocketUtil.generateAcceptKey(clientKey);

        // Build Upgrade Response
        response.setStatusCode(101);
        response.setStatusMessage("Switching Protocols");

        response.addHeader("Upgrade", "websocket");
        response.addHeader("Connection", "Upgrade");
        response.addHeader("Sec-WebSocket-Accept", acceptKey);

        response.setProtocolUpgrade(true);

        return response;

    }

    private HttpResponse badRequest(String message) {

        HttpResponse response = new HttpResponse();

        response.setStatusCode(400);
        response.setStatusMessage("Bad Request");

        response.addHeader("Content-Type", "text/plain");

        response.setBody(message);

        return response;

    }

}