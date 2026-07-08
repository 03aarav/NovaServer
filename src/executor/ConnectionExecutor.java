package executor;

import context.ServerContext;
import protocol.ProtocolDispatcher;
import server.ClientConnection;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ConnectionExecutor {

    private final ExecutorService executor;
    private final ServerContext serverContext;


    public ConnectionExecutor(ServerContext serverContext) {

        executor = Executors.newCachedThreadPool();
        this.serverContext=serverContext;


    }

    public void execute(ClientConnection client) {

        executor.execute(() -> {

           ProtocolDispatcher protocolDispatcher = new ProtocolDispatcher(client,serverContext);
           protocolDispatcher.start();

        });

    }

}