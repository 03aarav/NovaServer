package NioServer.http;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.channels.SocketChannel;

public class NioResponseWriter {

    public ByteBuffer encode(
            NioHttpResponse response) {

        StringBuilder builder =
                new StringBuilder();

        /*
         * Status line
         *
         * HTTP/1.1 200 OK\r\n
         */
        builder.append("HTTP/1.1 ")
                .append(response.getStatusCode())
                .append(" ")
                .append(response.getStatusMessage())
                .append("\r\n");

        /*
         * Headers
         */
        for (
                var entry :
                response.getHeaders().entrySet()
        ) {

            builder.append(entry.getKey())
                    .append(": ")
                    .append(entry.getValue())
                    .append("\r\n");
        }

        /*
         * Body
         */
        String body =
                response.getBody();

        if (body == null) {
            body = "";
        }

        byte[] bodyBytes =
                body.getBytes(
                        StandardCharsets.UTF_8
                );

        /*
         * Tell the client how many body bytes
         * are coming.
         */
        builder.append("Content-Length: ")
                .append(bodyBytes.length)
                .append("\r\n");

        /*
         * End of headers.
         */
        builder.append("\r\n");

        byte[] headerBytes =
                builder.toString()
                        .getBytes(
                                StandardCharsets.UTF_8
                        );

        /*
         * Combine headers + body.
         */
        ByteBuffer buffer =
                ByteBuffer.allocate(
                        headerBytes.length
                                + bodyBytes.length
                );

        buffer.put(headerBytes);

        buffer.put(bodyBytes);

        /*
         * Change buffer from WRITE mode
         * to READ mode.
         */
        buffer.flip();

        return buffer;
    }

    public void write(
            SocketChannel channel,
            ByteBuffer buffer)
            throws Exception {

        /*
         * write() may write fewer bytes than
         * buffer.remaining().
         *
         * Therefore keep writing while data
         * remains.
         */
        while (buffer.hasRemaining()) {

            channel.write(buffer);
        }
    }
}