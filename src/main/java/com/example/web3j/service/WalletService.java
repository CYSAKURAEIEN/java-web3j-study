package com.example.web3j.service;

import com.example.web3j.model.TransactionResult;
import com.example.web3j.model.WalletBalance;
import com.example.web3j.model.WalletInfo;
import com.example.web3j.transaction.TransactionManager;
import com.example.web3j.wallet.WalletManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.http.HttpService;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * 钱包服务 - 统一的钱包操作接口
 * 整合WalletManager和TransactionManager的功能
 */
public class WalletService implements AutoCloseable {
    private static final Logger logger = LoggerFactory.getLogger(WalletService.class);

    private final WalletManager walletManager;
    private final TransactionManager transactionManager;
    private final Web3j web3j;

    /**
     * 构造函数
     *
     * @param rpcUrl 以太坊节点RPC URL
     */
    public WalletService(String rpcUrl) {
        this.web3j = Web3j.build(new HttpService(rpcUrl));
        this.walletManager = new WalletManager();
        this.transactionManager = new TransactionManager(web3j);

        logger.info("钱包服务已初始化，连接到: {}", rpcUrl);
    }

    // ==================== 钱包管理功能 ====================

    /**
     * 创建新钱包
     */
    public Optional<WalletInfo> createWallet() {
        logger.info("正在创建新钱包...");
        return walletManager.createWallet();
    }

    /**
     * 从私钥导入钱包
     */
    public Optional<WalletInfo> importFromPrivateKey(String privateKey) {
        logger.info("正在从私钥导入钱包...");
        return walletManager.importFromPrivateKey(privateKey);
    }

    /**
     * 从助记词导入钱包
     */
    public Optional<WalletInfo> importFromMnemonic(String mnemonic, String password) {
        logger.info("正在从助记词导入钱包...");
        return walletManager.importFromMnemonic(mnemonic, password);
    }

    /**
     * 生成助记词
     */
    public String generateMnemonic() {
        return walletManager.generateMnemonic();
    }

    /**
     * 保存钱包到文件
     */
    public Optional<String> saveWalletToFile(
            WalletInfo walletInfo,
            String password,
            String destinationDirectory) {
        logger.info("正在保存钱包到文件: {}", destinationDirectory);
        return walletManager.saveWalletToFile(walletInfo, password, destinationDirectory);
    }

    /**
     * 从文件加载钱包
     */
    public Optional<WalletInfo> loadWalletFromFile(String walletFilePath, String password) {
        logger.info("正在从文件加载钱包: {}", walletFilePath);
        return walletManager.loadWalletFromFile(walletFilePath, password);
    }

    /**
     * 验证助记词
     */
    public boolean validateMnemonic(String mnemonic) {
        return walletManager.validateMnemonic(mnemonic);
    }

    // ==================== 交易管理功能 ====================

    /**
     * 获取钱包余额
     */
    public Optional<WalletBalance> getBalance(String address) {
        logger.info("正在查询余额: {}", address);
        return transactionManager.getBalance(address);
    }

    /**
     * 发送交易
     */
    public CompletableFuture<TransactionResult> sendTransaction(
            WalletInfo walletInfo,
            String toAddress,
            BigDecimal amount) {

        logger.info("正在发送交易: {} -> {}, 金额: {} ETH",
            walletInfo.address(), toAddress, amount);

        // 获取当前Gas价格
        BigInteger gasPrice = transactionManager.getGasPrice()
            .orElse(BigInteger.valueOf(20_000_000_000L)); // 默认20 Gwei

        // 默认Gas限制
        BigInteger gasLimit = BigInteger.valueOf(21000);

        return transactionManager.sendTransaction(
            walletInfo, toAddress, amount, gasPrice, gasLimit
        );
    }

    /**
     * 发送交易（自定义Gas参数）
     */
    public CompletableFuture<TransactionResult> sendTransaction(
            WalletInfo walletInfo,
            String toAddress,
            BigDecimal amount,
            BigInteger gasPrice,
            BigInteger gasLimit) {

        logger.info("正在发送交易: {} -> {}, 金额: {} ETH, Gas价格: {}, Gas限制: {}",
            walletInfo.address(), toAddress, amount, gasPrice, gasLimit);

        return transactionManager.sendTransaction(
            walletInfo, toAddress, amount, gasPrice, gasLimit
        );
    }

    /**
     * 等待交易确认
     */
    public CompletableFuture<TransactionResult> waitForTransactionReceipt(
            String transactionHash,
            int maxAttempts) {
        logger.info("正在等待交易确认: {}", transactionHash);
        return transactionManager.waitForTransactionReceipt(transactionHash, maxAttempts);
    }

    /**
     * 获取交易详情
     */
    public Optional<TransactionResult> getTransaction(String transactionHash) {
        logger.info("正在查询交易: {}", transactionHash);
        return transactionManager.getTransaction(transactionHash);
    }

    /**
     * 估算Gas费用
     */
    public Optional<BigInteger> estimateGas(String from, String to, BigInteger value) {
        return transactionManager.estimateGas(from, to, value);
    }

    /**
     * 获取当前Gas价格
     */
    public Optional<BigInteger> getGasPrice() {
        return transactionManager.getGasPrice();
    }

    // ==================== 辅助功能 ====================

    /**
     * 检查连接状态
     */
    public boolean isConnected() {
        try {
            web3j.web3ClientVersion().send();
            return true;
        } catch (Exception e) {
            logger.error("连接检查失败", e);
            return false;
        }
    }

    /**
     * 获取网络版本
     */
    public Optional<String> getNetworkVersion() {
        try {
            return Optional.of(web3j.netVersion().send().getNetVersion());
        } catch (Exception e) {
            logger.error("获取网络版本失败", e);
            return Optional.empty();
        }
    }

    /**
     * 获取当前区块号
     */
    public Optional<BigInteger> getCurrentBlockNumber() {
        try {
            return Optional.of(
                web3j.ethBlockNumber().send().getBlockNumber()
            );
        } catch (Exception e) {
            logger.error("获取区块号失败", e);
            return Optional.empty();
        }
    }

    @Override
    public void close() {
        if (web3j != null) {
            web3j.shutdown();
            logger.info("钱包服务已关闭");
        }
    }
}
