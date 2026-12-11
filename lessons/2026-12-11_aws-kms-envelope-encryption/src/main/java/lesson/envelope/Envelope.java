package lesson.envelope;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Properties;
import software.amazon.awssdk.core.SdkBytes;

record Envelope(SdkBytes wrappedKey, byte[] nonce, byte[] ciphertext) {
    private static final String FORMAT = "lesson-aes-gcm-v1";

    void write(Path path) throws IOException {
        var fields = new Properties();
        var encoder = Base64.getEncoder();
        fields.setProperty("format", FORMAT);
        fields.setProperty("wrappedKey", encoder.encodeToString(wrappedKey.asByteArray()));
        fields.setProperty("nonce", encoder.encodeToString(nonce));
        fields.setProperty("ciphertext", encoder.encodeToString(ciphertext));
        try (var writer = Files.newBufferedWriter(path)) {
            fields.store(writer, null);
        }
    }

    static Envelope read(Path path) throws IOException {
        var fields = new Properties();
        try (var reader = Files.newBufferedReader(path)) {
            fields.load(reader);
        }
        if (!FORMAT.equals(fields.getProperty("format"))) {
            throw new IOException("Unsupported envelope format");
        }
        byte[] wrapped = decode(fields, "wrappedKey");
        byte[] nonce = decode(fields, "nonce");
        byte[] ciphertext = decode(fields, "ciphertext");
        if (wrapped.length == 0 || nonce.length != AesGcm.NONCE_BYTES || ciphertext.length < 16) {
            throw new IOException("Invalid envelope field length");
        }
        return new Envelope(SdkBytes.fromByteArray(wrapped), nonce, ciphertext);
    }

    private static byte[] decode(Properties fields, String name) throws IOException {
        String encoded = fields.getProperty(name);
        if (encoded == null) {
            throw new IOException("Missing envelope field: " + name);
        }
        try {
            return Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException malformed) {
            throw new IOException("Invalid Base64 field: " + name, malformed);
        }
    }
}
