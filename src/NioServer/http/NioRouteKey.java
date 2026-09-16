package NioServer.http;

import java.util.Objects;

public class NioRouteKey {

    private final String method;
    private final String path;

    public NioRouteKey(
            String method,
            String path) {

        this.method = method;
        this.path = path;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    @Override
    public boolean equals(Object object) {

        if (this == object) {
            return true;
        }

        if (!(object instanceof NioRouteKey)) {
            return false;
        }

        NioRouteKey other =
                (NioRouteKey) object;

        return Objects.equals(
                method,
                other.method
        )
                &&
                Objects.equals(
                        path,
                        other.path
                );
    }

    @Override
    public int hashCode() {

        return Objects.hash(
                method,
                path
        );
    }
}