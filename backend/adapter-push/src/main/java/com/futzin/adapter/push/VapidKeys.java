package com.futzin.adapter.push;

import com.zerodeplibs.webpush.VAPIDKeyPair;
import com.zerodeplibs.webpush.VAPIDKeyPairs;
import com.zerodeplibs.webpush.key.PrivateKeySources;
import com.zerodeplibs.webpush.key.PublicKeySources;
import java.math.BigInteger;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.ECPrivateKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPrivateKeySpec;
import java.util.Base64;

/** Par de chaves VAPID no formato base64url, o mesmo gerado por {@code web-push generate-vapid-keys}. */
public final class VapidKeys {

    private final String publicKey;
    private final VAPIDKeyPair keyPair;

    private VapidKeys(String publicKey, VAPIDKeyPair keyPair) {
        this.publicKey = publicKey;
        this.keyPair = keyPair;
    }

    public static VapidKeys of(String publicKey, String privateKey) {
        byte[] publicBytes = Base64.getUrlDecoder().decode(publicKey);
        byte[] privateBytes = Base64.getUrlDecoder().decode(privateKey);
        return new VapidKeys(publicKey, VAPIDKeyPairs.of(
                PrivateKeySources.ofECPrivateKey(privateKey(privateBytes)),
                PublicKeySources.ofUncompressedBytes(publicBytes)));
    }

    String publicKey() {
        return publicKey;
    }

    VAPIDKeyPair keyPair() {
        return keyPair;
    }

    private static ECPrivateKey privateKey(byte[] scalar) {
        try {
            AlgorithmParameters parameters = AlgorithmParameters.getInstance("EC");
            parameters.init(new ECGenParameterSpec("secp256r1"));
            ECParameterSpec curve = parameters.getParameterSpec(ECParameterSpec.class);
            return (ECPrivateKey) KeyFactory.getInstance("EC")
                    .generatePrivate(new ECPrivateKeySpec(new BigInteger(1, scalar), curve));
        } catch (GeneralSecurityException failure) {
            throw new IllegalArgumentException("Chave privada VAPID inválida", failure);
        }
    }
}
