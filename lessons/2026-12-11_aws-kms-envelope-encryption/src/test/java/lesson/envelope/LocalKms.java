package lesson.envelope;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.kms.KmsClient;
import software.amazon.awssdk.services.kms.model.DataKeySpec;
import software.amazon.awssdk.services.kms.model.DecryptRequest;
import software.amazon.awssdk.services.kms.model.DecryptResponse;
import software.amazon.awssdk.services.kms.model.GenerateDataKeyRequest;
import software.amazon.awssdk.services.kms.model.GenerateDataKeyResponse;
import software.amazon.awssdk.services.kms.model.InvalidCiphertextException;

final class LocalKms implements KmsClient {
    static final String LESSON_KEY_ID = "local-lesson-key";
    private final byte[] wrappingKey = AesGcm.randomBytes(32);
    private int decryptCalls;
    private int returnedKeys;

    @Override
    public GenerateDataKeyResponse generateDataKey(GenerateDataKeyRequest request) {
        if (!LESSON_KEY_ID.equals(request.keyId()) || request.keySpec() != DataKeySpec.AES_256) {
            throw new IllegalArgumentException("The fixture expects its key and AES_256");
        }
        byte[] dataKey = AesGcm.randomBytes(32);
        byte[] nonce = AesGcm.randomBytes(AesGcm.NONCE_BYTES);
        try {
            byte[] wrapped = AesGcm.apply(Cipher.ENCRYPT_MODE, wrappingKey, nonce,
                    encodeContext(request.encryptionContext()), dataKey);
            byte[] blob = ByteBuffer.allocate(nonce.length + wrapped.length)
                    .put(nonce).put(wrapped).array();
            return GenerateDataKeyResponse.builder()
                    .keyId(LESSON_KEY_ID)
                    .plaintext(SdkBytes.fromByteArray(dataKey))
                    .ciphertextBlob(SdkBytes.fromByteArray(blob))
                    .build();
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException(failure);
        } finally {
            Arrays.fill(dataKey, (byte) 0);
        }
    }

    @Override
    public DecryptResponse decrypt(DecryptRequest request) {
        decryptCalls++;
        if (!LESSON_KEY_ID.equals(request.keyId())) {
            throw invalidCiphertext();
        }
        byte[] blob = request.ciphertextBlob().asByteArray();
        if (blob.length != AesGcm.NONCE_BYTES + 32 + 16) {
            throw invalidCiphertext();
        }
        byte[] nonce = Arrays.copyOfRange(blob, 0, AesGcm.NONCE_BYTES);
        byte[] ciphertext = Arrays.copyOfRange(blob, AesGcm.NONCE_BYTES, blob.length);
        try {
            byte[] key = AesGcm.apply(Cipher.DECRYPT_MODE, wrappingKey, nonce,
                    encodeContext(request.encryptionContext()), ciphertext);
            try {
                returnedKeys++;
                return DecryptResponse.builder()
                        .keyId(LESSON_KEY_ID).plaintext(SdkBytes.fromByteArray(key)).build();
            } finally {
                Arrays.fill(key, (byte) 0);
            }
        } catch (AEADBadTagException invalid) {
            throw invalidCiphertext();
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private byte[] encodeContext(Map<String, String> context) {
        var bytes = new ByteArrayOutputStream();
        try (var output = new DataOutputStream(bytes)) {
            for (var entry : new TreeMap<>(context).entrySet()) {
                output.writeUTF(entry.getKey());
                output.writeUTF(entry.getValue());
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        return bytes.toByteArray();
    }

    private InvalidCiphertextException invalidCiphertext() {
        return InvalidCiphertextException.builder().message("Local key unwrap failed").build();
    }

    int decryptCalls() {
        return decryptCalls;
    }

    int returnedKeys() {
        return returnedKeys;
    }

    @Override
    public String serviceName() {
        return "kms";
    }

    @Override
    public void close() {
        Arrays.fill(wrappingKey, (byte) 0);
    }
}
