package lesson.envelope;

import java.util.Map;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.kms.KmsClient;
import software.amazon.awssdk.services.kms.model.DataKeySpec;

final class KmsDataKeys {
    private final KmsClient kms;
    private final String keyId;

    KmsDataKeys(KmsClient kms, String keyId) {
        this.kms = kms;
        this.keyId = keyId;
    }

    Material generate(Map<String, String> context) {
        var response = kms.generateDataKey(request -> request
                .keyId(keyId)
                .keySpec(DataKeySpec.AES_256)
                .encryptionContext(context));

        return new Material(response.plaintext().asByteArray(), response.ciphertextBlob());
    }

    byte[] unwrap(SdkBytes wrappedKey, Map<String, String> context) {
        var response = kms.decrypt(request -> request
                .keyId(keyId)
                .ciphertextBlob(wrappedKey)
                .encryptionContext(context));

        return response.plaintext().asByteArray();
    }

    record Material(byte[] plaintext, SdkBytes wrapped) {}
}
