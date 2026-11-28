package com.dostoevsky.library.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверки хеширования паролей: пароль никогда не хранится в открытом виде,
 * хеш недетерминирован (соль), проверка корректна.
 */
class BCryptUtilTest {

    @Test
    @DisplayName("Хеш не совпадает с паролем и проверяется корректно")
    void hashIsVerifiableAndNotPlaintext() {
        String plain = "admin123";
        String hash = BCryptUtil.hashPassword(plain);

        assertNotEquals(plain, hash, "хеш не должен совпадать с паролем");
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$"), "формат BCrypt");
        assertTrue(BCryptUtil.checkPassword(plain, hash));
    }

    @Test
    @DisplayName("Неверный пароль отклоняется")
    void wrongPasswordIsRejected() {
        String hash = BCryptUtil.hashPassword("admin123");
        assertFalse(BCryptUtil.checkPassword("admin124", hash));
        assertFalse(BCryptUtil.checkPassword("", hash));
    }

    @Test
    @DisplayName("Одинаковые пароли дают разные хеши (соль)")
    void hashesUseSalt() {
        String a = BCryptUtil.hashPassword("secret");
        String b = BCryptUtil.hashPassword("secret");
        assertNotEquals(a, b, "соль должна делать хеши разными");
        assertTrue(BCryptUtil.checkPassword("secret", a));
        assertTrue(BCryptUtil.checkPassword("secret", b));
    }

    @Test
    @DisplayName("Некорректный хеш приводит к ошибке, а не к ложному успеху")
    void malformedHashFails() {
        assertThrows(IllegalArgumentException.class,
                () -> BCryptUtil.checkPassword("secret", "not-a-bcrypt-hash"));
    }
}
