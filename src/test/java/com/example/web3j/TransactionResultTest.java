package com.example.web3j;

import com.example.web3j.model.TransactionResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 交易结果测试
 * 测试Sealed接口和Pattern Matching
 */
@DisplayName("交易结果测试")
class TransactionResultTest {

    @Test
    @DisplayName("应该成功创建Success结果")
    void shouldCreateSuccessResult() {
        // Given
        String txHash = "0x123abc";
        String from = "0xfrom";
        String to = "0xto";
        BigInteger value = BigInteger.valueOf(1000);
        BigInteger gasUsed = BigInteger.valueOf(21000);
        String blockHash = "0xblock";
        BigInteger blockNumber = BigInteger.valueOf(12345);

        // When
        TransactionResult result = new TransactionResult.Success(
            txHash, from, to, value, gasUsed, blockHash, blockNumber
        );

        // Then
        assertInstanceOf(TransactionResult.Success.class, result);

        if (result instanceof TransactionResult.Success success) {
            assertEquals(txHash, success.transactionHash());
            assertEquals(from, success.from());
            assertEquals(to, success.to());
            assertEquals(value, success.value());
            assertEquals(gasUsed, success.gasUsed());
            assertEquals(blockHash, success.blockHash());
            assertEquals(blockNumber, success.blockNumber());
        }
    }

    @Test
    @DisplayName("应该成功创建Pending结果")
    void shouldCreatePendingResult() {
        // Given
        String txHash = "0x123abc";
        String from = "0xfrom";
        String to = "0xto";
        BigInteger value = BigInteger.valueOf(1000);

        // When
        TransactionResult result = new TransactionResult.Pending(
            txHash, from, to, value
        );

        // Then
        assertInstanceOf(TransactionResult.Pending.class, result);

        if (result instanceof TransactionResult.Pending pending) {
            assertEquals(txHash, pending.transactionHash());
            assertEquals(from, pending.from());
            assertEquals(to, pending.to());
            assertEquals(value, pending.value());
        }
    }

    @Test
    @DisplayName("应该成功创建Failed结果")
    void shouldCreateFailedResult() {
        // Given
        String txHash = "0x123abc";
        String errorMessage = "Gas too low";
        Throwable cause = new RuntimeException("Test error");

        // When
        TransactionResult result = new TransactionResult.Failed(
            txHash, errorMessage, cause
        );

        // Then
        assertInstanceOf(TransactionResult.Failed.class, result);

        if (result instanceof TransactionResult.Failed failed) {
            assertEquals(txHash, failed.transactionHash());
            assertEquals(errorMessage, failed.errorMessage());
            assertEquals(cause, failed.cause());
        }
    }

    @Test
    @DisplayName("Success应该验证交易哈希")
    void shouldValidateTransactionHashInSuccess() {
        // When & Then
        assertThrows(
            IllegalArgumentException.class,
            () -> new TransactionResult.Success(
                null, "from", "to",
                BigInteger.ZERO, BigInteger.ZERO,
                "block", BigInteger.ZERO
            ),
            "应该拒绝null交易哈希"
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new TransactionResult.Success(
                "", "from", "to",
                BigInteger.ZERO, BigInteger.ZERO,
                "block", BigInteger.ZERO
            ),
            "应该拒绝空交易哈希"
        );
    }

    @Test
    @DisplayName("Failed应该提供默认错误消息")
    void shouldProvideDefaultErrorMessageInFailed() {
        // When
        TransactionResult result = new TransactionResult.Failed(
            "0x123", null, null
        );

        // Then
        if (result instanceof TransactionResult.Failed failed) {
            assertEquals("Unknown error", failed.errorMessage());
        }
    }

    @Test
    @DisplayName("formatResult应该正确格式化Success结果")
    void shouldFormatSuccessResult() {
        // Given
        TransactionResult result = new TransactionResult.Success(
            "0x123abc",
            "0xfrom",
            "0xto",
            BigInteger.valueOf(1000),
            BigInteger.valueOf(21000),
            "0xblock",
            BigInteger.valueOf(12345)
        );

        // When
        String formatted = result.formatResult();

        // Then
        assertNotNull(formatted);
        assertTrue(formatted.contains("交易成功"));
        assertTrue(formatted.contains("0x123abc"));
        assertTrue(formatted.contains("0xfrom"));
        assertTrue(formatted.contains("0xto"));
    }

    @Test
    @DisplayName("formatResult应该正确格式化Pending结果")
    void shouldFormatPendingResult() {
        // Given
        TransactionResult result = new TransactionResult.Pending(
            "0x123abc",
            "0xfrom",
            "0xto",
            BigInteger.valueOf(1000)
        );

        // When
        String formatted = result.formatResult();

        // Then
        assertNotNull(formatted);
        assertTrue(formatted.contains("交易等待中"));
        assertTrue(formatted.contains("0x123abc"));
    }

    @Test
    @DisplayName("formatResult应该正确格式化Failed结果")
    void shouldFormatFailedResult() {
        // Given
        TransactionResult result = new TransactionResult.Failed(
            "0x123abc",
            "Gas too low",
            null
        );

        // When
        String formatted = result.formatResult();

        // Then
        assertNotNull(formatted);
        assertTrue(formatted.contains("交易失败"));
        assertTrue(formatted.contains("Gas too low"));
    }

    @Test
    @DisplayName("应该使用Pattern Matching进行类型检查")
    void shouldUsePatternMatchingForTypeChecking() {
        // Given
        TransactionResult success = new TransactionResult.Success(
            "0x123", "from", "to",
            BigInteger.ZERO, BigInteger.ZERO,
            "block", BigInteger.ZERO
        );

        TransactionResult pending = new TransactionResult.Pending(
            "0x456", "from", "to", BigInteger.ZERO
        );

        TransactionResult failed = new TransactionResult.Failed(
            "0x789", "error", null
        );

        // When & Then - 使用Pattern Matching
        String successType = switch (success) {
            case TransactionResult.Success s -> "success";
            case TransactionResult.Pending p -> "pending";
            case TransactionResult.Failed f -> "failed";
        };
        assertEquals("success", successType);

        String pendingType = switch (pending) {
            case TransactionResult.Success s -> "success";
            case TransactionResult.Pending p -> "pending";
            case TransactionResult.Failed f -> "failed";
        };
        assertEquals("pending", pendingType);

        String failedType = switch (failed) {
            case TransactionResult.Success s -> "success";
            case TransactionResult.Pending p -> "pending";
            case TransactionResult.Failed f -> "failed";
        };
        assertEquals("failed", failedType);
    }
}
