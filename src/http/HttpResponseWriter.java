package http;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class HttpResponseWriter {

    public void write(HttpResponse response,
                      OutputStream outputStream) throws IOException {

        StringBuilder builder = new StringBuilder();

        // Status Line
        builder.append("HTTP/1.1 ")
                .append(response.getStatusCode())
                .append(" ")
                .append(response.getStatusMessage())
                .append("\r\n");

        // Headers
        for (Map.Entry<String, String> header :
                response.getHeaders().entrySet()) {

            builder.append(header.getKey())
                    .append(": ")
                    .append(header.getValue())
                    .append("\r\n");

        }

        // Blank line (End of Headers)
        builder.append("\r\n");

        // Body
        if (response.getBody() != null) {

            builder.append(response.getBody());

        }

        outputStream.write(
                builder.toString().getBytes(StandardCharsets.UTF_8)
        );

        outputStream.flush();

    }

}