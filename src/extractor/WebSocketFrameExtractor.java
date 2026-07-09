package extractor;


import extractor.MessageExtractor;
import server.BufferStorage;

public class WebSocketFrameExtractor implements MessageExtractor {

    @Override
    public byte[] tryExtract(BufferStorage buffer) {

        // Need at least the basic 2-byte WebSocket header.
        if (buffer.size() < 2) {
            return null;
        }

        int secondByte = buffer.get(1) & 0xFF;

        boolean masked = (secondByte & 0x80) != 0;

        long payloadLength = secondByte & 0x7F;

        int headerLength = 2;

        /*
         * Payload length 126:
         *
         * Next 2 bytes contain the actual payload length.
         */
        if (payloadLength == 126) {

            if (buffer.size() < 4) {
                return null;
            }

            payloadLength =
                    ((buffer.get(2) & 0xFFL) << 8)
                            |
                            (buffer.get(3) & 0xFFL);

            headerLength += 2;
        }

        /*
         * Payload length 127:
         *
         * Next 8 bytes contain the actual payload length.
         */
        else if (payloadLength == 127) {

            if (buffer.size() < 10) {
                return null;
            }

            payloadLength = 0;

            for (int i = 0; i < 8; i++) {

                payloadLength =
                        (payloadLength << 8)
                                |
                                (buffer.get(2 + i) & 0xFFL);
            }

            headerLength += 8;
        }

        /*
         * Client → Server frames contain a 4-byte masking key.
         */
        if (masked) {
            headerLength += 4;
        }

        long totalFrameLength =
                headerLength + payloadLength;

        if (totalFrameLength > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "WebSocket frame too large"
            );
        }

        /*
         * Frame is still incomplete.
         *
         * Leave everything inside BufferStorage
         * and wait for the next TCP read.
         */
        if (buffer.size() < totalFrameLength) {
            return null;
        }

        /*
         * Complete frame available.
         *
         * Extract exactly one frame and leave any
         * remaining bytes inside BufferStorage.
         */
        return buffer.extract((int) totalFrameLength);
    }
}