package executor;

import context.ServerContext;

import extractor.HttpMessageExtractor;
import extractor.MessageExtractor;
import extractor.WebSocketFrameExtractor;
import protocol.ProtocolDispatcher;

import server.ClientConnection;
import server.ConnectionState;


import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ConnectionExecutor {

    private final ExecutorService executor;
    private final ServerContext serverContext;

    private final MessageExtractor httpExtractor;
    private final MessageExtractor webSocketExtractor;

    public ConnectionExecutor(ServerContext serverContext) {

        this.executor = Executors.newCachedThreadPool();
        this.serverContext = serverContext;

        this.httpExtractor = new HttpMessageExtractor();
        this.webSocketExtractor = new WebSocketFrameExtractor();
    }

    public void execute(ClientConnection client) {

        executor.execute(() -> {

            try {

                while (!client.getSocket().isClosed()) {

                    boolean connected = client.readIncomingData();

                    if (!connected) {
                        break;
                    }

                    while (true) {

                        MessageExtractor extractor =
                                getExtractor(client.getState());

                        if (extractor == null) {
                            break;
                        }

                        byte[] completeMessage =
                                extractor.tryExtract(
                                        client.getBufferStorage()
                                );

                        if (completeMessage == null) {
                            break;
                        }

                        // Set the complete message as the InputStream
                        // used by the existing execution flow.
                        client.setCompleteMessage(completeMessage);

                        ProtocolDispatcher protocolDispatcher =
                                new ProtocolDispatcher(
                                        client,
                                        serverContext
                                );

                        protocolDispatcher.start();
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private MessageExtractor getExtractor(ConnectionState state) {

        if (state == ConnectionState.HTTP) {
            return httpExtractor;
        }

        if (state == ConnectionState.WEBSOCKET) {
            return webSocketExtractor;
        }

        return null;
    }
}