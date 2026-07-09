package extractor;



import server.BufferStorage;

import java.nio.charset.StandardCharsets;

public class HttpMessageExtractor implements MessageExtractor {

    private static final byte[] HEADER_END = {
            '\r', '\n', '\r', '\n'
    };

    @Override
    public byte[] tryExtract(BufferStorage buffer) {

        byte[] data = buffer.getAll();

        if (data.length < 4) {
            return null;
        }

        int headerEndIndex = findHeaderEnd(data);

        if (headerEndIndex == -1) {
            return null;
        }

        int headerLength = headerEndIndex + 4;

        String headers = new String(
                data,
                0,
                headerLength,
                StandardCharsets.ISO_8859_1
        );

        long contentLength = findContentLength(headers);

        long totalLength = headerLength + contentLength;

        if (totalLength > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "HTTP request too large"
            );
        }

        if (data.length < totalLength) {
            return null;
        }

        return buffer.extract((int) totalLength);
    }

    private int findHeaderEnd(byte[] data) {

        for (int i = 0; i <= data.length - 4; i++) {

            if (data[i] == HEADER_END[0]
                    && data[i + 1] == HEADER_END[1]
                    && data[i + 2] == HEADER_END[2]
                    && data[i + 3] == HEADER_END[3]) {

                return i;
            }
        }

        return -1;
    }

    private long findContentLength(String headers) {

        String[] lines = headers.split("\r\n");

        for (String line : lines) {

            int colonIndex = line.indexOf(':');

            if (colonIndex == -1) {
                continue;
            }

            String name = line
                    .substring(0, colonIndex)
                    .trim();

            if (!name.equalsIgnoreCase("Content-Length")) {
                continue;
            }

            String value = line
                    .substring(colonIndex + 1)
                    .trim();

            return Long.parseLong(value);
        }

        return 0;
    }
}