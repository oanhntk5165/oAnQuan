/* Băm và kiểm tra mật khẩu tài khoản. */

package com.ltm.oanquan.common;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;


public final class PasswordHasher {

    private static final int SO_VONG_LAP = 120_000;
    private static final int DO_DAI_MUOI = 16;    
    private static final int DO_DAI_BAM = 32;     
    private static final SecureRandom NGAU_NHIEN = new SecureRandom();

    private PasswordHasher() { }

    
    public static String hashPassword(String password) {
        byte[] salt = new byte[DO_DAI_MUOI];
        NGAU_NHIEN.nextBytes(salt);
        byte[] hash = computeHash(password, salt, SO_VONG_LAP, DO_DAI_BAM);
        Base64.Encoder ma = Base64.getEncoder();
        return SO_VONG_LAP + ":" + ma.encodeToString(salt) + ":" + ma.encodeToString(hash);
    }

    
    public static boolean verify(String password, String storedValue) {
        if (password == null || storedValue == null) return false;
        try {
            String[] parts = storedValue.split(":");
            if (parts.length != 3) return false;
            int rounds = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] storedHash = Base64.getDecoder().decode(parts[2]);
            byte[] computedHash = computeHash(password, salt, rounds, storedHash.length);
            
            return MessageDigest.isEqual(storedHash, computedHash);
        } catch (RuntimeException e) {
            return false;
        }
    }

    
    private static byte[] computeHash(String password, byte[] salt, int rounds, int byteLength) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, rounds, byteLength * 8);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Khong bam duoc mat khau", e);
        } finally {
            spec.clearPassword();
        }
    }
}
