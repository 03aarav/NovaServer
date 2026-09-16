package NioServer.http;

import java.util.LinkedHashMap;
import java.util.Map;

public class NioHttpResponse {

    private int statusCode;
    private String statusMessage;

    private final Map<String, String> headers;

    private String body;

    public NioHttpResponse() {

        headers = new LinkedHashMap<>();
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    public void setStatusMessage(
            String statusMessage) {

        this.statusMessage = statusMessage;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void addHeader(
            String name,
            String value) {

        headers.put(name, value);
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}