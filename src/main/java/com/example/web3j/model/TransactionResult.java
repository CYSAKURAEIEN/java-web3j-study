package com.example.web3j.model;

import java.math.BigInteger;

/**
 * 交易结果 - 使用Java 17的Sealed接口特性
 * Sealed接口限制了哪些类可以实现它，提供了更好的类型安全性
 */
public sealed interface TransactionResult
    permits TransactionResult.Success,
            TransactionResult.Pending,
            TransactionResult.Failed {

    /**
     * 交易成功
     */
    record Success(
        String transactionHash,
        String from,
        String to,
        BigInteger value,
        BigInteger gasUsed,
        String blockHash,
        BigInteger blockNumber
    ) implements TransactionResult {
        public Success {
            if (transactionHash == null || transactionHash.isBlank()) {
                throw new IllegalArgumentException("Transaction hash cannot be null or blank");
            }
        }
    }

    /**
     * 交易等待中
     */
    record Pending(
        String transactionHash,
        String from,
        String to,
        BigInteger value
    ) implements TransactionResult {
    }

    /**
     * 交易失败
     */
    record Failed(
        String transactionHash,
        String errorMessage,
        Throwable cause
    ) implements TransactionResult {
        public Failed {
            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = "Unknown error";
            }
        }
    }

    /**
     * 使用Pattern Matching进行类型匹配 - Java 21特性
     */
    default String formatResult() {
        return switch (this) {
            case Success(var hash, var from, var to, var value, var gasUsed, var blockHash, var blockNumber) ->
                """
                ✓ 交易成功
                  交易哈希: %s
                  从: %s
                  到: %s
                  金额: %s Wei
                  Gas消耗: %s
                  区块: #%s
                """.formatted(hash, from, to, value, gasUsed, blockNumber);

            case Pending(var hash, var from, var to, var value) ->
                """
                ⏳ 交易等待中
                  交易哈希: %s
                  从: %s
                  到: %s
                  金额: %s Wei
                """.formatted(hash, from, to, value);

            case Failed(var hash, var error, var cause) ->
                """
                ✗ 交易失败
                  交易哈希: %s
                  错误信息: %s
                """.formatted(hash != null ? hash : "N/A", error);
        };
    }
}
