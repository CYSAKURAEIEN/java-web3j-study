package com.example.web3j.model;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;

/**
 * 钱包余额信息 - 使用Record
 */
public record WalletBalance(
        String address,
        BigInteger weiBalance,
        BigDecimal etherBalance
) {
    private static final BigDecimal WEI_TO_ETHER = new BigDecimal("1000000000000000000");

    /**
     * 从Wei创建余额对象
     */
    public static WalletBalance fromWei(String address, BigInteger wei) {
        BigDecimal ether = new BigDecimal(wei)
                .divide(WEI_TO_ETHER, 18, RoundingMode.HALF_UP);
        return new WalletBalance(address, wei, ether);
    }

    /**
     * 格式化显示
     */
    public String format() {
        return """
               钱包地址: %s
               余额 (Wei): %s
               余额 (ETH): %s
               """.formatted(address, weiBalance, etherBalance.toPlainString());
    }

    /**
     * 是否有足够的余额
     */
    public boolean hasSufficientBalance(BigInteger required) {
        return weiBalance.compareTo(required) >= 0;
    }
}
