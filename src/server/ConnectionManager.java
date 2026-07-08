package server;

import executor.ConnectionExecutor;

import java.io.IOException;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class ConnectionManager {

    private final List<ClientConnection> connections;


    public ConnectionManager() {

        connections = new ArrayList<>();

    }

    public void register(ClientConnection clientConnection) {



            connections.add(clientConnection);
            System.out.println("Client Registered");
            System.out.println("Total Connections : " + connections.size());



    }

    public void remove(ClientConnection client) {

        connections.remove(client);

    }

}