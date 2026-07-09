package http;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpResponse {

    private int statusCode;

    private String statusMessage;

    private String body;

    // Used to notify HttpHandler that this response upgrades
    // the connection to another protocol (WebSocket).
    private boolean protocolUpgrade;

    private final Map<String, String> headers;

    public HttpResponse() {

        headers = new HashMap<>();

    }

    // ---------------- Status ----------------

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    // ---------------- Body ----------------

    public String getBody() {
        return body;
    }

    public void setBody(String body) {

        this.body = body;

        if (body != null) {

            addHeader(
                    "Content-Length",
                    String.valueOf(
                            body.getBytes(StandardCharsets.UTF_8).length
                    )
            );

        }

    }

    // ---------------- Headers ----------------

    public void addHeader(String key, String value) {

        headers.put(key, value);

    }

    public String getHeader(String key) {

        return headers.get(key);

    }

    public Map<String, String> getHeaders() {

        return headers;

    }

    // ---------------- Protocol Upgrade ----------------

    public boolean isProtocolUpgrade() {

        return protocolUpgrade;

    }

    public void setProtocolUpgrade(boolean protocolUpgrade) {

        this.protocolUpgrade = protocolUpgrade;

    }

}