package server;

import context.ServerContext;
import executor.ConnectionExecutor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;

public class WebSocketServer {

    private final int port;
    private ServerSocket serverSocket;
    private final ConnectionManager connectionManager;
    private final ConnectionExecutor connectionExecutor;
    private final ServerContext serverContext;

    public WebSocketServer(int port, ServerContext servercontext) {
        this.port = port;
        this.connectionManager = servercontext.getConnectionManager();
        this.connectionExecutor = new ConnectionExecutor(servercontext);
        this.serverContext = servercontext;

    }

    public void start() {

        try {

            serverSocket = new ServerSocket(port,1024);




            System.out.println("==================================");
            System.out.println("WebSocket Server Started");
            System.out.println("Listening on port " + port);
            System.out.println("==================================");

            while (true) {
                Socket socket = serverSocket.accept();
                socket.setSoTimeout(1000);
                System.out.println("New TCP Connection Accepted");
                ClientConnection clientConnection = new ClientConnection(socket);
                connectionManager.register(clientConnection);
                System.out.println("client Connection registered Successfully");
                connectionExecutor.execute(clientConnection);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}