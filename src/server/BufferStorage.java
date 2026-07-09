package server;

import java.util.Arrays;

public class BufferStorage {

    private byte[] data = new byte[0];

    /**
     * Append newly received TCP bytes to existing buffered bytes.
     */
    public synchronized void append(byte[] incoming) {

        if (incoming == null || incoming.length == 0) {
            return;
        }

        byte[] newData = Arrays.copyOf(
                data,
                data.length + incoming.length
        );

        System.arraycopy(
                incoming,
                0,
                newData,
                data.length,
                incoming.length
        );

        data = newData;
    }

    /**
     * Number of currently available bytes.
     */
    public synchronized int size() {
        return data.length;
    }

    /**
     * Peek at a byte without removing it.
     */
    public synchronized byte get(int index) {

        if (index < 0 || index >= data.length) {
            throw new IndexOutOfBoundsException(
                    "Invalid buffer index: " + index
            );
        }

        return data[index];
    }

    /**
     * Returns a copy of all currently buffered bytes
     * without consuming them.
     */
    public synchronized byte[] getAll() {
        return Arrays.copyOf(data, data.length);
    }

    /**
     * Extract the first `length` bytes and remove them
     * from the buffer.
     */
    public synchronized byte[] extract(int length) {

        if (length < 0 || length > data.length) {
            throw new IllegalArgumentException(
                    "Cannot extract " + length +
                            " bytes. Available: " + data.length
            );
        }

        byte[] result = Arrays.copyOfRange(
                data,
                0,
                length
        );

        data = Arrays.copyOfRange(
                data,
                length,
                data.length
        );

        return result;
    }

    /**
     * Clear all buffered bytes.
     */
    public synchronized void clear() {
        data = new byte[0];
    }

    public synchronized boolean isEmpty() {
        return data.length == 0;
    }
}