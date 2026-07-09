package extractor;

import server.BufferStorage;

public interface MessageExtractor {

    byte[] tryExtract(BufferStorage buffer);
}
