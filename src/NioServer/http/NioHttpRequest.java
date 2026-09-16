package NioServer.http;

import java.util.HashMap;
import java.util.Map;

public class NioHttpRequest {

    private String method;
    private String path;
    private String version;

    private final Map<String, String> headers;
    private final Map<String, String> queryParams;

    private String body;

    public NioHttpRequest() {

        headers = new HashMap<>();
        queryParams = new HashMap<>();
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public void addHeader(
            String name,
            String value) {

        headers.put(name, value);
    }

    public String getHeader(String name) {
        return headers.get(name);
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void addQueryParam(
            String name,
            String value) {

        queryParams.put(name, value);
    }

    public String getQueryParam(String name) {
        return queryParams.get(name);
    }

    public Map<String, String> getQueryParams() {
        return queryParams;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }
}