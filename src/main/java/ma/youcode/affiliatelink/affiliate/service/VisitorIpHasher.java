package ma.youcode.affiliatelink.affiliate.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

/** Hashes visitor IPs with a secret key, so stored hashes cannot be reversed by trying every IP. */
@Component
class VisitorIpHasher {
    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    VisitorIpHasher(@Value("${affiliatelink.ip-hash-secret}") String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("affiliatelink.ip-hash-secret must not be blank");
        }
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    String hash(String ip) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(ip.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HmacSHA256 is not available", exception);
        }
    }
}
