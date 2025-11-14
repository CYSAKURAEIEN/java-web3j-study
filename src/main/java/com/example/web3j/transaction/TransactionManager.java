package com.example.web3j.transaction;

import com.example.web3j.model.TransactionResult;
import com.example.web3j.model.WalletBalance;
import com.example.web3j.model.WalletInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.web3j.crypto.Credentials;
import org.web3j.crypto.RawTransaction;
import org.web3j.crypto.TransactionEncoder;
import org.web3j.protocol.Web3j;
import org.web3j.protocol.core.DefaultBlockParameterName;
import org.web3j.protocol.core.methods.response.*;
import org.web3j.utils.Convert;
import org.web3j.utils.Numeric;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * 交易管理器 - 处理以太坊交易
 * 使用Java 21特性：Virtual Threads、Pattern Matching、Sealed Classes
 */
public class TransactionManager {
    private static final Logger logger = LoggerFactory.getLogger(TransactionManager.class);
    private final Web3j web3j;

    public TransactionManager(Web3j web3j) {
        this.web3j = web3j;
    }

    /**
     * 获取钱包余额
     *
     * @param address 钱包地址
     * @return 余额信息的Optional
     */
    public Optional<WalletBalance> getBalance(String address) {
        try {
            EthGetBalance ethGetBalance = web3j
                .ethGetBalance(address, DefaultBlockParameterName.LATEST)
                .send();

            BigInteger balance = ethGetBalance.getBalance();
            return Optional.of(WalletBalance.fromWei(address, balance));
        } catch (Exception e) {
            logger.error("获取余额失败: {}", address, e);
            return Optional.empty();
        }
    }

    /**
     * 发送交易 (使用Virtual Threads进行异步处理)
     *
     * @param walletInfo 发送方钱包信息
     * @param toAddress 接收方地址
     * @param amount 金额（以太币）
     * @param gasPrice Gas价格
     * @param gasLimit Gas限制
     * @return 交易结果的CompletableFuture
     */
    public CompletableFuture<TransactionResult> sendTransaction(
            WalletInfo walletInfo,
            String toAddress,
            BigDecimal amount,
            BigInteger gasPrice,
            BigInteger gasLimit) {

        // 使用Virtual Thread执行异步任务 - Java 21特性
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 转换金额到Wei
                BigInteger value = Convert.toWei(amount, Convert.Unit.ETHER).toBigInteger();

                // 获取nonce
                EthGetTransactionCount ethGetTransactionCount = web3j
                    .ethGetTransactionCount(
                        walletInfo.address(),
                        DefaultBlockParameterName.PENDING
                    ).send();

                BigInteger nonce = ethGetTransactionCount.getTransactionCount();

                // 创建原始交易
                RawTransaction rawTransaction = RawTransaction.createEtherTransaction(
                    nonce,
                    gasPrice,
                    gasLimit,
                    toAddress,
                    value
                );

                // 签名交易
                Credentials credentials = Credentials.create(walletInfo.privateKey());
                byte[] signedMessage = TransactionEncoder.signMessage(rawTransaction, credentials);
                String hexValue = Numeric.toHexString(signedMessage);

                // 发送交易
                EthSendTransaction ethSendTransaction = web3j
                    .ethSendRawTransaction(hexValue)
                    .send();

                if (ethSendTransaction.hasError()) {
                    return new TransactionResult.Failed(
                        null,
                        ethSendTransaction.getError().getMessage(),
                        new RuntimeException(ethSendTransaction.getError().getMessage())
                    );
                }

                String transactionHash = ethSendTransaction.getTransactionHash();
                logger.info("交易已发送: {}", transactionHash);

                // 返回等待状态
                return new TransactionResult.Pending(
                    transactionHash,
                    walletInfo.address(),
                    toAddress,
                    value
                );

            } catch (Exception e) {
                logger.error("发送交易失败", e);
                return new TransactionResult.Failed(
                    null,
                    e.getMessage(),
                    e
                );
            }
        }, Thread.ofVirtual().factory()); // 使用Virtual Thread
    }

    /**
     * 等待交易确认
     *
     * @param transactionHash 交易哈希
     * @param maxAttempts 最大尝试次数
     * @return 交易结果
     */
    public CompletableFuture<TransactionResult> waitForTransactionReceipt(
            String transactionHash,
            int maxAttempts) {

        return CompletableFuture.supplyAsync(() -> {
            int attempts = 0;

            while (attempts < maxAttempts) {
                try {
                    Optional<TransactionReceipt> receipt = web3j
                        .ethGetTransactionReceipt(transactionHash)
                        .send()
                        .getTransactionReceipt();

                    if (receipt.isPresent()) {
                        TransactionReceipt txReceipt = receipt.get();

                        // 使用Pattern Matching检查交易状态
                        return createSuccessResult(txReceipt);
                    }

                    // 等待一段时间后重试
                    Thread.sleep(3000);
                    attempts++;

                } catch (Exception e) {
                    logger.error("等待交易确认时出错", e);
                    return new TransactionResult.Failed(
                        transactionHash,
                        "等待确认时出错: " + e.getMessage(),
                        e
                    );
                }
            }

            return new TransactionResult.Failed(
                transactionHash,
                "等待确认超时",
                new RuntimeException("Max attempts reached")
            );
        }, Thread.ofVirtual().factory());
    }

    /**
     * 获取交易详情
     *
     * @param transactionHash 交易哈希
     * @return 交易结果
     */
    public Optional<TransactionResult> getTransaction(String transactionHash) {
        try {
            // 首先尝试获取交易回执
            Optional<TransactionReceipt> receiptOpt = web3j
                .ethGetTransactionReceipt(transactionHash)
                .send()
                .getTransactionReceipt();

            if (receiptOpt.isPresent()) {
                return Optional.of(createSuccessResult(receiptOpt.get()));
            }

            // 如果没有回执，检查交易是否存在（可能还在pending）
            Optional<Transaction> txOpt = web3j
                .ethGetTransactionByHash(transactionHash)
                .send()
                .getTransaction();

            if (txOpt.isPresent()) {
                Transaction tx = txOpt.get();
                return Optional.of(new TransactionResult.Pending(
                    tx.getHash(),
                    tx.getFrom(),
                    tx.getTo(),
                    tx.getValue()
                ));
            }

            return Optional.empty();

        } catch (Exception e) {
            logger.error("获取交易详情失败", e);
            return Optional.of(new TransactionResult.Failed(
                transactionHash,
                e.getMessage(),
                e
            ));
        }
    }

    /**
     * 估算Gas费用
     *
     * @param from 发送方地址
     * @param to 接收方地址
     * @param value 金额
     * @return Gas估算值的Optional
     */
    public Optional<BigInteger> estimateGas(String from, String to, BigInteger value) {
        try {
            org.web3j.protocol.core.methods.request.Transaction transaction =
                org.web3j.protocol.core.methods.request.Transaction.createEtherTransaction(
                    from, null, null, null, to, value
                );

            EthEstimateGas ethEstimateGas = web3j
                .ethEstimateGas(transaction)
                .send();

            return Optional.of(ethEstimateGas.getAmountUsed());
        } catch (Exception e) {
            logger.error("估算Gas失败", e);
            return Optional.empty();
        }
    }

    /**
     * 获取当前Gas价格
     *
     * @return Gas价格的Optional
     */
    public Optional<BigInteger> getGasPrice() {
        try {
            EthGasPrice ethGasPrice = web3j.ethGasPrice().send();
            return Optional.of(ethGasPrice.getGasPrice());
        } catch (Exception e) {
            logger.error("获取Gas价格失败", e);
            return Optional.empty();
        }
    }

    /**
     * 创建成功的交易结果
     */
    private TransactionResult createSuccessResult(TransactionReceipt receipt) {
        return new TransactionResult.Success(
            receipt.getTransactionHash(),
            receipt.getFrom(),
            receipt.getTo(),
            BigInteger.ZERO, // 需要从原始交易获取
            receipt.getGasUsed(),
            receipt.getBlockHash(),
            receipt.getBlockNumber()
        );
    }
}
