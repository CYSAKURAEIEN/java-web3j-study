package com.example.web3j.examples;

import com.example.web3j.model.TransactionResult;
import com.example.web3j.model.WalletBalance;
import com.example.web3j.model.WalletInfo;
import com.example.web3j.service.WalletService;
import com.example.web3j.util.NetworkConfig;

import java.math.BigDecimal;

/**
 * 快速开始示例 - 展示基本的钱包操作
 * 使用Java 21特性进行开发
 */
public class QuickStartExample {

    public static void main(String[] args) {
        // 使用本地Ganache网络进行测试
        String rpcUrl = NetworkConfig.GANACHE.getRpcUrl();

        // 使用try-with-resources自动关闭资源 - Java 7+特性
        try (WalletService walletService = new WalletService(rpcUrl)) {

            System.out.println("=== Web3j 钱包快速开始示例 ===\n");

            // 1. 创建新钱包
            System.out.println("1. 创建新钱包");
            WalletInfo wallet = walletService.createWallet()
                .orElseThrow(() -> new RuntimeException("创建钱包失败"));

            System.out.println("✓ 钱包地址: " + wallet.address());
            System.out.println();

            // 2. 生成助记词
            System.out.println("2. 生成助记词");
            String mnemonic = walletService.generateMnemonic();
            System.out.println("✓ 助记词: " + mnemonic);
            System.out.println();

            // 3. 从助记词导入钱包
            System.out.println("3. 从助记词导入钱包");
            WalletInfo importedWallet = walletService
                .importFromMnemonic(mnemonic, "")
                .orElseThrow(() -> new RuntimeException("导入钱包失败"));

            System.out.println("✓ 导入的钱包地址: " + importedWallet.address());
            System.out.println();

            // 4. 查询余额
            System.out.println("4. 查询余额");
            WalletBalance balance = walletService.getBalance(wallet.address())
                .orElseThrow(() -> new RuntimeException("查询余额失败"));

            System.out.println(balance.format());

            // 5. 演示Pattern Matching - 检查余额
            System.out.println("5. 检查余额状态");
            String balanceStatus = checkBalance(balance);
            System.out.println(balanceStatus);
            System.out.println();

            // 6. 获取网络信息
            System.out.println("6. 网络信息");
            walletService.getNetworkVersion()
                .ifPresent(version -> System.out.println("网络版本: " + version));

            walletService.getCurrentBlockNumber()
                .ifPresent(blockNumber -> System.out.println("当前区块号: " + blockNumber));

            walletService.getGasPrice()
                .ifPresent(gasPrice -> System.out.println("当前Gas价格: " + gasPrice + " Wei"));

            System.out.println();

            // 7. 演示交易（注释掉，因为需要实际的余额）
            System.out.println("7. 发送交易示例 (需要有余额才能执行)");
            demonstrateSendTransaction(walletService, wallet);

        } catch (Exception e) {
            System.err.println("示例运行出错: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 使用Pattern Matching检查余额状态 - Java 21特性
     */
    private static String checkBalance(WalletBalance balance) {
        // 虽然WalletBalance不是sealed class，但我们可以用if-pattern matching
        if (balance.etherBalance().compareTo(BigDecimal.ZERO) == 0) {
            return "⚠ 余额为0，需要充值";
        } else if (balance.etherBalance().compareTo(BigDecimal.ONE) < 0) {
            return "ℹ 余额较低: " + balance.etherBalance() + " ETH";
        } else {
            return "✓ 余额充足: " + balance.etherBalance() + " ETH";
        }
    }

    /**
     * 演示发送交易
     */
    private static void demonstrateSendTransaction(
            WalletService walletService,
            WalletInfo fromWallet) {

        // 创建一个接收方钱包用于演示
        WalletInfo toWallet = walletService.createWallet()
            .orElseThrow(() -> new RuntimeException("创建接收方钱包失败"));

        System.out.println("接收方地址: " + toWallet.address());

        // 检查余额
        WalletBalance balance = walletService.getBalance(fromWallet.address())
            .orElseThrow(() -> new RuntimeException("查询余额失败"));

        if (balance.weiBalance().compareTo(java.math.BigInteger.ZERO) == 0) {
            System.out.println("⚠ 发送方余额为0，跳过交易示例");
            return;
        }

        // 发送少量ETH
        BigDecimal amount = new BigDecimal("0.001");

        System.out.println("正在发送 " + amount + " ETH...");

        walletService.sendTransaction(fromWallet, toWallet.address(), amount)
            .thenCompose(result -> {
                // 使用Switch表达式处理不同类型的结果 - Java 21特性
                String message = switch (result) {
                    case TransactionResult.Success s ->
                        "✓ 交易成功: " + s.transactionHash();
                    case TransactionResult.Pending p -> {
                        System.out.println("⏳ 交易等待确认: " + p.transactionHash());
                        yield "等待确认中...";
                    }
                    case TransactionResult.Failed f ->
                        "✗ 交易失败: " + f.errorMessage();
                };

                System.out.println(message);

                // 如果是Pending，等待确认
                if (result instanceof TransactionResult.Pending pending) {
                    return walletService.waitForTransactionReceipt(
                        pending.transactionHash(), 20
                    );
                }

                return java.util.concurrent.CompletableFuture.completedFuture(result);
            })
            .thenAccept(finalResult -> {
                System.out.println("\n最终结果:");
                System.out.println(finalResult.formatResult());
            })
            .exceptionally(e -> {
                System.err.println("交易过程出错: " + e.getMessage());
                return null;
            })
            .join(); // 等待完成
    }
}
