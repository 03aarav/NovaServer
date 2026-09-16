package NioServer;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SocketChannel;

public class NioConnection {

    private static final int BUFFER_SIZE = 8192;

    private final SocketChannel channel;

    private final ByteBuffer readBuffer;

    private ByteBuffer writeBuffer;

    public NioConnection(
            SocketChannel channel) {

        this.channel = channel;

        this.readBuffer =
                ByteBuffer.allocate(
                        BUFFER_SIZE
                );
    }

    public SocketChannel getChannel() {
        return channel;
    }

    public ByteBuffer getReadBuffer() {
        return readBuffer;
    }

    public ByteBuffer getWriteBuffer() {
        return writeBuffer;
    }

    public void setWriteBuffer(
            ByteBuffer writeBuffer) {

        this.writeBuffer = writeBuffer;
    }

    public void close()
            throws IOException {

        channel.close();
    }
}