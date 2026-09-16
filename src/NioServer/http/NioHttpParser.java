package NioServer.http;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

public class NioHttpParser {

    public NioHttpRequest parse(
            ByteBuffer buffer) {

        /*
         * Create a read-only view.
         *
         * We can inspect the bytes without
         * changing the original buffer's
         * position.
         */
        ByteBuffer view =
                buffer.asReadOnlyBuffer();

        /*
         * Decode the currently available
         * bytes into a String.
         */
        String requestText =
                StandardCharsets.UTF_8
                        .decode(view)
                        .toString();

        /*
         * HTTP headers end with:
         *
         * \r\n\r\n
         *
         * If we haven't received this sequence,
         * the HTTP request is incomplete.
         */
        int headerEnd =
                requestText.indexOf(
                        "\r\n\r\n"
                );

        if (headerEnd == -1) {
            return null;
        }

        /*
         * Extract only the HTTP header section.
         */
        String headerText =
                requestText.substring(
                        0,
                        headerEnd
                );

        String[] lines =
                headerText.split("\r\n");

        if (lines.length == 0) {
            return null;
        }

        /*
         * Create the NIO request.
         *
         * IMPORTANT:
         * This is NioHttpRequest, not the old
         * http.HttpRequest.
         */
        NioHttpRequest request =
                new NioHttpRequest();

        /*
         * First line:
         *
         * GET /health HTTP/1.1
         */
        parseRequestLine(
                lines[0],
                request
        );

        /*
         * Remaining lines are HTTP headers.
         */
        parseHeaders(
                lines,
                request
        );

        /*
         * The parser has consumed:
         *
         * request headers
         * +
         * \r\n\r\n
         */
        int requestLength =
                headerEnd + 4;

        /*
         * Move the ORIGINAL buffer's position.
         */
        buffer.position(
                buffer.position()
                        + requestLength
        );

        return request;
    }

    private void parseRequestLine(
            String requestLine,
            NioHttpRequest request) {

        /*
         * Example:
         *
         * GET /health HTTP/1.1
         */
        String[] parts =
                requestLine.split(" ");

        if (parts.length != 3) {
            throw new IllegalArgumentException(
                    "Invalid HTTP request line"
            );
        }

        /*
         * NIO implementation stores the
         * HTTP method as a String.
         */
        request.setMethod(
                parts[0]
        );

        parsePath(
                parts[1],
                request
        );

        request.setVersion(
                parts[2]
        );
    }

    private void parsePath(
            String rawPath,
            NioHttpRequest request) {

        int index =
                rawPath.indexOf('?');

        /*
         * No query parameters.
         */
        if (index == -1) {

            request.setPath(
                    rawPath
            );

            return;
        }

        /*
         * Everything before '?' is the path.
         */
        request.setPath(
                rawPath.substring(
                        0,
                        index
                )
        );

        /*
         * Everything after '?' is the
         * query string.
         */
        String queryString =
                rawPath.substring(
                        index + 1
                );

        parseQueryParams(
                queryString,
                request
        );
    }

    private void parseQueryParams(
            String queryString,
            NioHttpRequest request) {

        if (queryString.isEmpty()) {
            return;
        }

        /*
         * Example:
         *
         * name=Aarav&age=20
         */
        String[] params =
                queryString.split("&");

        for (String param : params) {

            /*
             * Split only once because the value
             * itself could contain '='.
             */
            String[] pair =
                    param.split("=", 2);

            if (pair.length == 2) {

                request.addQueryParam(
                        pair[0],
                        pair[1]
                );
            }
        }
    }

    private void parseHeaders(
            String[] lines,
            NioHttpRequest request) {

        /*
         * Start at index 1 because index 0
         * is the request line.
         */
        for (int i = 1;
             i < lines.length;
             i++) {

            String line =
                    lines[i];

            /*
             * Empty line means the end of
             * the HTTP headers.
             */
            if (line.isEmpty()) {
                break;
            }

            int index =
                    line.indexOf(':');

            if (index == -1) {

                throw new IllegalArgumentException(
                        "Invalid HTTP header"
                );
            }

            String key =
                    line.substring(
                            0,
                            index
                    ).trim();

            String value =
                    line.substring(
                            index + 1
                    ).trim();

            request.addHeader(
                    key,
                    value
            );
        }
    }
}
/**

Now there should be **zero imports from your old `http` package** in this parser.

The important flow is now:

        ```text
        SocketChannel
     ↓
ByteBuffer
     ↓
NioHttpParser
     ↓
NioHttpRequest
     ↓
NioHttpHandler
     ↓
NioHttpResponse
```

And your old implementation remains completely untouched. **/

