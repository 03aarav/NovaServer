package websocket;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public final class WebSocketUtil {

    private static final String GUID =
            "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    private WebSocketUtil() {

    }

    public static String generateAcceptKey(String clientKey) {

        try {

            String combined = clientKey + GUID;

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-1");

            byte[] hash =
                    digest.digest(
                            combined.getBytes(StandardCharsets.UTF_8)
                    );

            return Base64.getEncoder()
                    .encodeToString(hash);

        } catch (NoSuchAlgorithmException e) {

            throw new RuntimeException(
                    "SHA-1 Algorithm Not Available",
                    e
            );

        }

    }

}