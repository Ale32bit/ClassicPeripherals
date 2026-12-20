package me.alexdevs.classicPeripherals.core.orbit;

import java.nio.charset.StandardCharsets;

public class Utils {
    /**
     * Convert a buffer to a string.
     * This function assumes the string is null terminated.
     * If there is no null char, then the string is assumed to be the entire buffer.
     * @param bytes Buffer
     * @return String
     */
    public static String zstring(byte[] bytes) {
        var length = 0;
        for (byte b : bytes) {
            if (b == 0) {
                break;
            }
            length++;
        }
        return new String(bytes, 0, length, StandardCharsets.ISO_8859_1);
    }

    /**
     * Convert a string to a null terminated string buffer.
     * @param string String
     * @return Null terminated buffer.
     */
    public static byte[] zstring(String string) {
        var content = string.getBytes(StandardCharsets.ISO_8859_1);
        var buffer = new byte[content.length + 1];
        System.arraycopy(content, 0, buffer, 0, content.length);
        buffer[content.length] = 0;
        return buffer;
    }

    /**
     * Convert a buffer to a string.
     * This function assumes the string is of fixed length and will include null chars.
     * @param buffer Buffer
     * @return String
     */
    public static String fstring(byte[] buffer) {
        return new String(buffer, StandardCharsets.ISO_8859_1);
    }

    /**
     * Convert a string to a fixed length string buffer.
     * @param string String
     * @return Fixed length buffer.
     */
    public static byte[] fstring(String string) {
        return string.getBytes(StandardCharsets.ISO_8859_1);
    }

    public static int length(byte[] buffer, int length) {
        return Math.min(buffer.length, length);
    }
}
