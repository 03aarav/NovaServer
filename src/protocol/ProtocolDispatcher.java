package protocol;

import context.ServerContext;
import http.HttpHandler;
import server.ClientConnection;
import server.ConnectionState;
import websocket.WebSocketHandler;

public class ProtocolDispatcher {

    private final ClientConnection connection;

    private final HttpHandler httpHandler;
    private  final WebSocketHandler webSocketHandler;



    public ProtocolDispatcher(ClientConnection connection,
                              ServerContext context) {

        this.connection = connection;

        this.httpHandler =
                new HttpHandler(connection, context);

        this.webSocketHandler = new WebSocketHandler();

    }

    public void start() {

        System.out.println("Execution started");

        while (connection.getState() != ConnectionState.CLOSED) {

            try {

                switch (connection.getState()) {

                    case HTTP -> httpHandler.handle();

                    case WEBSOCKET -> webSocketHandler.handle();

                    case CLOSED -> {
                        return;
                    }

                }

            } catch (Exception e) {

                e.printStackTrace();

                connection.setState(ConnectionState.CLOSED);

            }

        }

    }

}