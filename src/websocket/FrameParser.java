package websocket;

public class FrameParser {

    public WebSocketFrame parse(byte[] data) {

        if (data == null || data.length < 2) {
            throw new IllegalArgumentException("Invalid WebSocket frame");
        }

        int index = 0;

        // -------------------------
        // First byte
        // -------------------------

        int firstByte = data[index++] & 0xFF;

        boolean fin = (firstByte & 0x80) != 0;

        int rsv = firstByte & 0x70;

        int opcode = firstByte & 0x0F;

        if (rsv != 0) {
            throw new IllegalArgumentException(
                    "RSV bits must be zero unless extensions are negotiated"
            );
        }

        // -------------------------
        // Second byte
        // -------------------------

        int secondByte = data[index++] & 0xFF;

        boolean masked = (secondByte & 0x80) != 0;

        long payloadLength = secondByte & 0x7F;

        // -------------------------
        // Extended payload length
        // -------------------------

        if (payloadLength == 126) {

            ensureAvailable(data, index, 2);

            payloadLength =
                    ((data[index] & 0xFF) << 8)
                            |
                            (data[index + 1] & 0xFF);

            index += 2;

        } else if (payloadLength == 127) {

            ensureAvailable(data, index, 8);

            payloadLength = 0;

            for (int i = 0; i < 8; i++) {

                payloadLength =
                        (payloadLength << 8)
                                |
                                (data[index++] & 0xFF);
            }
        }

        if (payloadLength > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Payload too large for this server"
            );
        }

        // -------------------------
        // Masking key
        // -------------------------

        byte[] maskingKey = null;

        if (masked) {

            ensureAvailable(data, index, 4);

            maskingKey = new byte[4];

            System.arraycopy(
                    data,
                    index,
                    maskingKey,
                    0,
                    4
            );

            index += 4;
        }

        // -------------------------
        // Payload
        // -------------------------

        int length = (int) payloadLength;

        ensureAvailable(data, index, length);

        byte[] payload = new byte[length];

        System.arraycopy(
                data,
                index,
                payload,
                0,
                length
        );

        // -------------------------
        // Unmask payload
        // -------------------------

        if (masked) {

            for (int i = 0; i < payload.length; i++) {

                payload[i] = (byte) (
                        payload[i]
                                ^
                                maskingKey[i % 4]
                );
            }
        }

        return new WebSocketFrame(
                fin,
                opcode,
                masked,
                payload
        );
    }

    private void ensureAvailable(
            byte[] data,
            int index,
            int requiredBytes
    ) {

        if (index + requiredBytes > data.length) {

            throw new IllegalArgumentException(
                    "Incomplete WebSocket frame"
            );
        }
    }
}