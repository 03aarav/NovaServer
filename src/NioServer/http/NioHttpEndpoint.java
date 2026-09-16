package NioServer.http;

public interface NioHttpEndpoint {

    NioHttpResponse execute(
            NioHttpRequest request
    );
}