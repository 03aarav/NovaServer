package server;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.Arrays;

public class ClientConnection {

    private static final int READ_BUFFER_SIZE = 8192;

    private final Socket socket;

    // Real TCP socket stream.
    // Only ClientConnection should read raw network bytes from this.
    private final InputStream socketInputStream;

    private final OutputStream outputStream;

    private final BufferStorage bufferStorage;

    // Current complete HTTP request or WebSocket frame.
    // Existing downstream parsers should use this.
    private InputStream inputStream;

    private ConnectionState state;


    public ClientConnection(Socket socket) throws IOException {

        this.socket = socket;

        this.socketInputStream = socket.getInputStream();

        this.outputStream = socket.getOutputStream();

        this.bufferStorage = new BufferStorage();

        this.state = ConnectionState.HTTP;
    }


    public boolean readIncomingData() throws IOException {

        byte[] readBuffer = new byte[READ_BUFFER_SIZE];

        int bytesRead = socketInputStream.read(readBuffer);

        if (bytesRead == -1) {
            return false;
        }

        byte[] incomingBytes =
                Arrays.copyOf(readBuffer, bytesRead);

        bufferStorage.append(incomingBytes);

        return true;
    }


    public void setCompleteMessage(byte[] completeMessage) {

        this.inputStream =
                new ByteArrayInputStream(completeMessage);
    }


    public Socket getSocket() {
        return socket;
    }


    /**
     * Existing execution flow uses this.
     * It contains only one complete HTTP request
     * or one complete WebSocket frame.
     */
    public InputStream getInputStream() {
        return inputStream;
    }


    public OutputStream getOutputStream() {
        return outputStream;
    }


    public BufferStorage getBufferStorage() {
        return bufferStorage;
    }


    public ConnectionState getState() {
        return state;
    }


    public void setState(ConnectionState state) {
        this.state = state;
    }

    public void close() throws IOException {
        state = ConnectionState.CLOSED;
        socket.close();
    }
}