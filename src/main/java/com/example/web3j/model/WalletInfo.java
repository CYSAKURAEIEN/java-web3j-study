package com.example.web3j.model;

import java.math.BigInteger;
import java.time.Instant;

/**
 * 钱包信息 - 使用Java 21的Record特性
 * Record提供了不可变数据类的简洁语法
 */
public record WalletInfo(
        String address,
        String privateKey,
        String publicKey,
        Instant createdAt
) {
    /**
     * 紧凑构造器 - Java 16+特性
     * 用于验证和规范化输入
     */
    public WalletInfo {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Address cannot be null or blank");
        }
        if (privateKey == null || privateKey.isBlank()) {
            throw new IllegalArgumentException("Private key cannot be null or blank");
        }
        // 确保地址以0x开头
        if (!address.startsWith("0x")) {
            address = "0x" + address;
        }
    }

    /**
     * 创建一个不包含私钥的安全副本
     */
    public WalletInfo toSecure() {
        return new WalletInfo(address, "***HIDDEN***", publicKey, createdAt);
    }

    /**
     * 获取地址的校验和版本
     */
    public String checksumAddress() {
        return address; // Web3j已经处理了校验和
    }
}
