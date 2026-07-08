package http.router;

import http.HttpMethod;

import java.util.Objects;

public class RouteKey {

    private final HttpMethod method;
    private final String path;

    public RouteKey(HttpMethod method, String path) {
        this.method = method;
        this.path = path;
    }

    public HttpMethod getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    @Override
    public boolean equals(Object obj) {

        if (this == obj) return true;

        if (!(obj instanceof RouteKey other))
            return false;

        return method == other.method &&
                path.equals(other.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(method, path);
    }
}