package http;

import java.util.HashMap;
import java.util.Map;

public class HttpRequest {

    private HttpMethod method;

    private String path;

    private String version;

    private String body;

    private final Map<String, String> headers;

    private final Map<String, String> queryParams;

    public HttpRequest() {

        headers = new HashMap<>();

        queryParams = new HashMap<>();

    }

    // ---------------- Method ----------------

    public HttpMethod getMethod() {
        return method;
    }

    public void setMethod(HttpMethod method) {
        this.method = method;
    }

    // ---------------- Path ----------------

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    // ---------------- Version ----------------

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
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

    // ---------------- Query Parameters ----------------

    public void addQueryParam(String key, String value) {

        queryParams.put(key, value);

    }

    public String getQueryParam(String key) {

        return queryParams.get(key);

    }

    public Map<String, String> getQueryParams() {

        return queryParams;

    }

    // ---------------- Body ----------------

    public String getBody() {

        return body;

    }

    public void setBody(String body) {

        this.body = body;

    }

}