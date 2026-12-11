package lesson.envelope;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Map;
import javax.crypto.Cipher;

final class EnvelopeFiles {
    private final KmsDataKeys keys;

    EnvelopeFiles(KmsDataKeys keys) {
        this.keys = keys;
    }

    void seal(byte[] source, Path target, String objectId)
            throws GeneralSecurityException, IOException {
        var material = keys.generate(contextFor(objectId));
        try {
            byte[] nonce = AesGcm.randomBytes(AesGcm.NONCE_BYTES);
            byte[] ciphertext = AesGcm.apply(Cipher.ENCRYPT_MODE, material.plaintext(),
                    nonce, objectId.getBytes(UTF_8), source);
            new Envelope(material.wrapped(), nonce, ciphertext).write(target);
        } finally {
            Arrays.fill(material.plaintext(), (byte) 0);
        }
    }

    byte[] open(Path path, String objectId)
            throws GeneralSecurityException, IOException {
        var envelope = Envelope.read(path);
        byte[] key = keys.unwrap(envelope.wrappedKey(), contextFor(objectId));
        try {
            return AesGcm.apply(Cipher.DECRYPT_MODE, key, envelope.nonce(),
                    objectId.getBytes(UTF_8), envelope.ciphertext());
        } finally {
            Arrays.fill(key, (byte) 0);
        }
    }

    private static Map<String, String> contextFor(String objectId) {
        return Map.of("purpose", "order-export", "objectId", objectId);
    }
}
