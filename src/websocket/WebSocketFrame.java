package websocket;

import java.nio.charset.StandardCharsets;

public class WebSocketFrame {

    private final boolean fin;
    private final int opcode;
    private final boolean masked;
    private final byte[] payload;

    public WebSocketFrame(boolean fin, int opcode, boolean masked, byte[] payload) {
        this.fin = fin;
        this.opcode = opcode;
        this.masked = masked;
        this.payload = payload;
    }

    public boolean isFin() {
        return fin;
    }

    public int getOpcode() {
        return opcode;
    }

    public boolean isMasked() {
        return masked;
    }

    public byte[] getPayload() {
        return payload;
    }

    public String getTextPayload() {
        return new String(payload, StandardCharsets.UTF_8);
    }

    public boolean isText() {
        return opcode == 0x1;
    }

    public boolean isBinary() {
        return opcode == 0x2;
    }

    public boolean isClose() {
        return opcode == 0x8;
    }

    public boolean isPing() {
        return opcode == 0x9;
    }

    public boolean isPong() {
        return opcode == 0xA;
    }
}