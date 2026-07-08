package server;

import protocol.ProtocolDispatcher;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

public class ClientConnection {

    private final Socket socket;

    private final InputStream inputStream;

    private final OutputStream outputStream;

    private ConnectionState state;



    public ClientConnection(Socket socket) throws IOException {

        this.socket = socket;

        this.inputStream = socket.getInputStream();

        this.outputStream = socket.getOutputStream();

        this.state = ConnectionState.HTTP;


    }

    public void start() {



    }

    public Socket getSocket() {
        return socket;
    }

    public InputStream getInputStream() {
        return inputStream;
    }

    public OutputStream getOutputStream() {
        return outputStream;
    }

    public ConnectionState getState() {
        return state;
    }

    public void setState(ConnectionState state) {
        this.state = state;
    }
}