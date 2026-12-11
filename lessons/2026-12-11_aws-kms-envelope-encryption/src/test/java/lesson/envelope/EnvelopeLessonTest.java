package lesson.envelope;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Properties;
import java.util.Set;
import javax.crypto.AEADBadTagException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.amazon.awssdk.services.kms.model.InvalidCiphertextException;

class EnvelopeLessonTest {
    private static final String OBJECT_ID = "orders-17";
    @TempDir Path directory;

    @Test
    void roundTrip() throws Exception {
        byte[] source = orderFile();
        Path packet = directory.resolve("orders.envelope");
        try (var kms = new LocalKms()) {
            var keys = new KmsDataKeys(kms, LocalKms.LESSON_KEY_ID);
            var writer = new EnvelopeFiles(keys);
            writer.seal(source, packet, OBJECT_ID);

            var fields = new Properties();
            try (var reader = Files.newBufferedReader(packet)) {
                fields.load(reader);
            }
            assertEquals(Set.of("format", "wrappedKey", "nonce", "ciphertext"),
                    fields.stringPropertyNames());
            assertFalse(Files.readString(packet).contains("order-17,29000"));

            var reader = new EnvelopeFiles(keys);
            byte[] restored = reader.open(packet, OBJECT_ID);
            assertArrayEquals(source, restored);
            assertEquals(1, kms.returnedKeys());
            System.out.println("stored: format, wrappedKey, nonce, ciphertext");
            System.out.println("round trip: matched original " + restored.length + " bytes");
        }
    }

    @Test
    void contextMismatch() throws Exception {
        byte[] source = orderFile();
        Path packet = directory.resolve("orders.envelope");
        try (var kms = new LocalKms()) {
            var files = new EnvelopeFiles(new KmsDataKeys(kms, LocalKms.LESSON_KEY_ID));
            files.seal(source, packet, OBJECT_ID);
            byte[] saved = Files.readAllBytes(packet);

            assertThrows(InvalidCiphertextException.class,
                    () -> files.open(packet, "orders-18"));
            assertEquals(1, kms.decryptCalls());
            assertEquals(0, kms.returnedKeys());
            assertArrayEquals(saved, Files.readAllBytes(packet));
            assertArrayEquals(source, files.open(packet, OBJECT_ID));
            System.out.println("wrong object ID: rejected before data key returned");
            System.out.println("original object ID: restored from the same envelope");
        }
    }

    @Test
    void damagedCiphertext() throws Exception {
        byte[] source = orderFile();
        Path packet = directory.resolve("orders.envelope");
        Path damaged = directory.resolve("damaged.envelope");
        try (var kms = new LocalKms()) {
            var files = new EnvelopeFiles(new KmsDataKeys(kms, LocalKms.LESSON_KEY_ID));
            files.seal(source, packet, OBJECT_ID);

            var original = Envelope.read(packet);
            byte[] changed = original.ciphertext().clone();
            changed[0] ^= 1;
            new Envelope(original.wrappedKey(), original.nonce(), changed).write(damaged);

            assertThrows(AEADBadTagException.class, () -> files.open(damaged, OBJECT_ID));
            assertEquals(1, kms.returnedKeys());
            assertArrayEquals(original.ciphertext(), Envelope.read(packet).ciphertext());
            assertArrayEquals(source, files.open(packet, OBJECT_ID));
            System.out.println("modified ciphertext: data key returned, GCM rejected");
            System.out.println("original envelope: restored");
        }
    }

    @Test
    void largeFileAndFreshDataKey() throws Exception {
        byte[] source = new byte[5000];
        byte[] row = orderFile();
        for (int i = 0; i < source.length; i++) {
            source[i] = row[i % row.length];
        }
        Path first = directory.resolve("first.envelope");
        Path second = directory.resolve("second.envelope");
        try (var kms = new LocalKms()) {
            var files = new EnvelopeFiles(new KmsDataKeys(kms, LocalKms.LESSON_KEY_ID));
            files.seal(source, first, OBJECT_ID);
            files.seal(source, second, OBJECT_ID);

            var a = Envelope.read(first);
            var b = Envelope.read(second);
            assertFalse(a.wrappedKey().equals(b.wrappedKey()));
            assertFalse(Arrays.equals(a.ciphertext(), b.ciphertext()));
            assertArrayEquals(source, files.open(first, OBJECT_ID));
            assertArrayEquals(source, files.open(second, OBJECT_ID));
            System.out.println("5000 bytes: both envelopes restored");
            System.out.println("same input: different wrapped keys and ciphertext");
        }
    }

    private byte[] orderFile() throws Exception {
        try (var input = getClass().getResourceAsStream("/orders.csv")) {
            return input.readAllBytes();
        }
    }
}
