package http;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;

public class HttpParser {

    public HttpRequest parse(InputStream input) throws IOException {

        BufferedReader reader =
                new BufferedReader(new InputStreamReader(input));

        String requestLine = reader.readLine();

        if (requestLine == null || requestLine.isBlank()) {
            return null;
        }

        HttpRequest request = new HttpRequest();

        parseRequestLine(requestLine, request);

        parseHeaders(reader, request);

        parseBody(reader, request);

        return request;
    }

    private void parseRequestLine(String requestLine,
                                  HttpRequest request) {

        String[] parts = requestLine.split(" ");

        if (parts.length != 3) {
            throw new IllegalArgumentException("Invalid HTTP Request Line");
        }

        request.setMethod(HttpMethod.valueOf(parts[0]));

        parsePath(parts[1], request);

        request.setVersion(parts[2]);

    }

    private void parsePath(String rawPath,
                           HttpRequest request) {

        int index = rawPath.indexOf('?');

        if (index == -1) {

            request.setPath(rawPath);

            return;
        }

        request.setPath(rawPath.substring(0, index));

        String queryString =
                rawPath.substring(index + 1);

        parseQueryParams(queryString, request);

    }

    private void parseQueryParams(String queryString,
                                  HttpRequest request) {

        String[] params = queryString.split("&");

        for (String param : params) {

            String[] pair = param.split("=", 2);

            if (pair.length == 2) {

                request.addQueryParam(pair[0], pair[1]);

            }
        }

    }

    private void parseHeaders(BufferedReader reader,
                              HttpRequest request)
            throws IOException {

        String line;

        while ((line = reader.readLine()) != null) {

            if (line.isBlank()) {
                break;
            }

            int index = line.indexOf(':');

            if (index == -1) {
                continue;
            }

            String key =
                    line.substring(0, index).trim();

            String value =
                    line.substring(index + 1).trim();

            request.addHeader(key, value);

        }

    }

    private void parseBody(BufferedReader reader,
                           HttpRequest request)
            throws IOException {

        String contentLength =
                request.getHeader("Content-Length");

        if (contentLength == null) {
            return;
        }

        int length =
                Integer.parseInt(contentLength);

        char[] buffer = new char[length];

        int read = reader.read(buffer);

        if (read > 0) {

            request.setBody(
                    new String(buffer, 0, read)
            );

        }

    }

}


