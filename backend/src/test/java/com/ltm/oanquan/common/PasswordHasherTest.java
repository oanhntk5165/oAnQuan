/* Kiểm thử chức năng băm và xác minh mật khẩu. */

package com.ltm.oanquan.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


class PasswordHasherTest {

    @Test
    void acceptsCorrectPassword() {
        String bam = PasswordHasher.hashPassword("abc123");
        assertTrue(PasswordHasher.verify("abc123", bam));
    }

    @Test
    void rejectsIncorrectPassword() {
        String bam = PasswordHasher.hashPassword("abc123");
        assertFalse(PasswordHasher.verify("abc124", bam));
        assertFalse(PasswordHasher.verify("", bam));
    }

    @Test
    void differentSaltProducesDifferentHash() {
        assertNotEquals(PasswordHasher.hashPassword("abc123"), PasswordHasher.hashPassword("abc123"));
    }

    @Test
    void isStoredHashFormatInvalid() {
        assertFalse(PasswordHasher.verify("abc123", "khong phai chuoi bam"));
        assertFalse(PasswordHasher.verify("abc123", null));
        assertFalse(PasswordHasher.verify(null, PasswordHasher.hashPassword("abc123")));
    }

    @Test
    void hashStringWithinColumnLimit() {
        assertTrue(PasswordHasher.hashPassword("abc123").length() <= 100);
    }
}
