package http;

import java.util.HashMap;
import java.util.Map;

public class HttpResponse {

    private int statusCode;

    private String statusMessage;

    private String body;

    private final Map<String, String> headers;

    public HttpResponse() {

        headers = new HashMap<>();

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

    public void setStatusMessage(String statusMessage) {
        this.statusMessage = statusMessage;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {

        this.body = body;

        addHeader("Content-Length",
                String.valueOf(body.getBytes().length));

    }

    public void addHeader(String key, String value) {

        headers.put(key, value);

    }

    public Map<String, String> getHeaders() {

        return headers;

    }

}