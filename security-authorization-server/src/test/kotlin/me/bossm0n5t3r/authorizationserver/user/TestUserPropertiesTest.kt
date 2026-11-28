package me.bossm0n5t3r.authorizationserver.user

import kotlin.test.assertFailsWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class TestUserPropertiesTest {
    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun init_throws_IllegalArgumentException_if_password_is_blank(password: String) {
        assertFailsWith<IllegalArgumentException> { TestUserProperties(password) }
    }
}
