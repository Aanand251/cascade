
package com.cascade.file_service.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@DataRedisTest
class RedisConnectionTest {

    @Autowired
    private RedisConnectionFactory redisConnectionFactory;

    @Test
    void shouldConnectToRedisSuccessfully() {
        try (RedisConnection connection =
                     redisConnectionFactory.getConnection()) {

            String response = connection.ping();

            assertEquals("PONG", response);
        }
    }

    @Test
    void shouldSetGetAndDeleteValueInRedis() {
        byte[] key = ("test:" + UUID.randomUUID())
                .getBytes(StandardCharsets.UTF_8);

        byte[] value = "Cascade Redis Test"
                .getBytes(StandardCharsets.UTF_8);

        try (RedisConnection connection =
                     redisConnectionFactory.getConnection()) {

            // SET
            connection.stringCommands().set(key, value);

            // GET
            byte[] retrievedValue =
                    connection.stringCommands().get(key);

            assertNotNull(retrievedValue);
            assertEquals(
                    "Cascade Redis Test",
                    new String(retrievedValue, StandardCharsets.UTF_8)
            );

            // DELETE
            Long deletedCount =
                    connection.keyCommands().del(key);

            assertEquals(1L, deletedCount);

            // Verify deletion
            assertNull(connection.stringCommands().get(key));

        } finally {
            // Cleanup in case an assertion fails
            try (RedisConnection cleanup =
                         redisConnectionFactory.getConnection()) {
                cleanup.keyCommands().del(key);
            }
        }
    }
}
