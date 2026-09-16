package executor;

import context.ServerContext;

import extractor.HttpMessageExtractor;
import extractor.MessageExtractor;
import extractor.WebSocketFrameExtractor;
import protocol.ProtocolDispatcher;

import server.ClientConnection;
import server.ConnectionState;

import java.io.IOException;
import java.net.SocketTimeoutException;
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

                    /*
                     * Wait for incoming TCP data.
                     *
                     * If no data arrives within the socket timeout
                     * (5 seconds), SocketTimeoutException is thrown.
                     */
                    boolean connected = client.readIncomingData();

                    if (!connected) {
                        break;
                    }

                    /*
                     * There may be multiple complete messages
                     * already available in the buffer.
                     *
                     * Keep extracting until the buffer does not
                     * contain a complete message.
                     */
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

                        /*
                         * No complete message available yet.
                         *
                         * Go back to readIncomingData() and wait
                         * for more TCP data.
                         */
                        if (completeMessage == null) {
                            break;
                        }

                        /*
                         * Set the complete message as the InputStream
                         * used by the existing execution flow.
                         */
                        client.setCompleteMessage(completeMessage);

                        ProtocolDispatcher protocolDispatcher =
                                new ProtocolDispatcher(
                                        client,
                                        serverContext
                                );

                        protocolDispatcher.start();
                    }
                }

            } catch (SocketTimeoutException e) {

                /*
                 * No data was received within the idle timeout.
                 *
                 * This is a normal connection termination,
                 * not a server error.
                 */
                System.out.println(
                        "Client connection timed out due to inactivity."
                );

                try {
                    client.close();
                } catch (IOException ex) {
                    ex.printStackTrace();
                }

            } catch (Exception e) {

                /*
                 * Unexpected error while processing the connection.
                 */
                e.printStackTrace();

                try {
                    client.close();
                } catch (IOException ex) {
                    ex.printStackTrace();
                }

            } finally {

                /*
                 * Regardless of how the connection ended,
                 * remove the ClientConnection from the manager.
                 */
                serverContext
                        .getConnectionManager()
                        .remove(client);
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

