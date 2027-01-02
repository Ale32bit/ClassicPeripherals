package me.alexdevs.classicPeripherals.core;

import me.alexdevs.classicPeripherals.ClassicPeripherals;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public class Compression {
    private static final Charset CHARSET = StandardCharsets.ISO_8859_1;
    private static final int MAX_ITERATIONS = 10_000;
    private static final int MAX_EXPANSION_RATIO = 100;

    public static String inflate(String data) throws DataFormatException {
        var inflater = new Inflater();
        var compressed = data.getBytes(CHARSET);

        try {
            inflater.setInput(compressed);

            var baos = new ByteArrayOutputStream(Math.min(compressed.length * 4, ClassicPeripherals.CONFIG.cryptographicInflateLimit));
            var buffer = new byte[1024];

            var iterations = 0;
            var staleCount = 0;
            var inflatedSize = 0;

            while (!inflater.finished()) {
                iterations++;
                if (iterations > MAX_ITERATIONS) {
                    throw new DataFormatException("Too many iterations");
                }
                if (inflater.needsDictionary()) {
                    throw new DataFormatException("Dictionary required in compressed data");
                }

                if (inflater.needsInput()) {
                    throw new DataFormatException("Incomplete compressed data");
                }

                var count = inflater.inflate(buffer);
                if (count == 0) {
                    staleCount++;
                    if (staleCount > 10) {
                        throw new DataFormatException("Inflater made no progress");
                    }
                } else {
                    inflatedSize += count;
                    if (inflatedSize > ClassicPeripherals.CONFIG.cryptographicInflateLimit) {
                        throw new DataFormatException("Inflated data exceeds limit");
                    }

                    if (compressed.length > 0 && inflatedSize / compressed.length > MAX_EXPANSION_RATIO) {
                        throw new DataFormatException("Inflated data exceeds expansion ratio");
                    }

                    baos.write(buffer, 0, count);
                    staleCount = 0;
                }
            }

            return baos.toString(CHARSET);
        } finally {
            inflater.end();
        }
    }

    public static String deflate(String data) {
        var bytes = data.getBytes(CHARSET);
        var deflater = new Deflater();
        deflater.setInput(bytes);
        deflater.finish();

        var baos = new ByteArrayOutputStream();
        var buffer = new byte[1024];
        while (!deflater.finished()) {
            var count = deflater.deflate(buffer);
            baos.write(buffer, 0, count);
        }

        deflater.end();

        return baos.toString(CHARSET);
    }
}
