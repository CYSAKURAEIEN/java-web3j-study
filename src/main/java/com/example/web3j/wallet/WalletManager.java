package com.example.web3j.wallet;

import com.example.web3j.model.WalletInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.web3j.crypto.*;

import java.io.File;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;

/**
 * 钱包管理器 - 负责钱包的创建、导入和管理
 * 使用Java 21特性：Record、Optional、Text Blocks等
 */
public class WalletManager {
    private static final Logger logger = LoggerFactory.getLogger(WalletManager.class);
    private static final SecureRandom secureRandom = new SecureRandom();

    /**
     * 创建新钱包
     *
     * @return 包含钱包信息的Optional
     */
    public Optional<WalletInfo> createWallet() {
        try {
            // 生成新的密钥对
            ECKeyPair keyPair = Keys.createEcKeyPair(secureRandom);
            return Optional.of(createWalletInfo(keyPair));
        } catch (Exception e) {
            logger.error("创建钱包失败", e);
            return Optional.empty();
        }
    }

    /**
     * 从私钥导入钱包
     *
     * @param privateKey 私钥（十六进制字符串）
     * @return 包含钱包信息的Optional
     */
    public Optional<WalletInfo> importFromPrivateKey(String privateKey) {
        try {
            // 移除可能的0x前缀
            String cleanKey = privateKey.startsWith("0x")
                ? privateKey.substring(2)
                : privateKey;

            // 创建密钥对
            ECKeyPair keyPair = ECKeyPair.create(
                new java.math.BigInteger(cleanKey, 16)
            );

            return Optional.of(createWalletInfo(keyPair));
        } catch (Exception e) {
            logger.error("从私钥导入钱包失败", e);
            return Optional.empty();
        }
    }

    /**
     * 从助记词导入钱包
     *
     * @param mnemonic 助记词
     * @param password 密码（可选）
     * @return 包含钱包信息的Optional
     */
    public Optional<WalletInfo> importFromMnemonic(String mnemonic, String password) {
        try {
            // 从助记词生成种子
            byte[] seed = MnemonicUtils.generateSeed(mnemonic, password);

            // 生成主密钥对
            ECKeyPair masterKeyPair = ECKeyPair.create(
                org.web3j.crypto.Hash.sha256(seed)
            );

            return Optional.of(createWalletInfo(masterKeyPair));
        } catch (Exception e) {
            logger.error("从助记词导入钱包失败", e);
            return Optional.empty();
        }
    }

    /**
     * 生成助记词
     *
     * @return 助记词字符串
     */
    public String generateMnemonic() {
        byte[] initialEntropy = new byte[16];
        secureRandom.nextBytes(initialEntropy);
        return MnemonicUtils.generateMnemonic(initialEntropy);
    }

    /**
     * 保存钱包到文件
     *
     * @param walletInfo 钱包信息
     * @param password 加密密码
     * @param destinationDirectory 目标目录
     * @return 钱包文件路径的Optional
     */
    public Optional<String> saveWalletToFile(
            WalletInfo walletInfo,
            String password,
            String destinationDirectory) {
        try {
            // 从私钥恢复密钥对
            String cleanKey = walletInfo.privateKey().startsWith("0x")
                ? walletInfo.privateKey().substring(2)
                : walletInfo.privateKey();

            ECKeyPair keyPair = ECKeyPair.create(
                new java.math.BigInteger(cleanKey, 16)
            );

            // 创建钱包文件
            String walletFileName = WalletUtils.generateWalletFile(
                password,
                keyPair,
                new File(destinationDirectory),
                false
            );

            String fullPath = destinationDirectory + File.separator + walletFileName;
            logger.info("钱包已保存到: {}", fullPath);

            return Optional.of(fullPath);
        } catch (Exception e) {
            logger.error("保存钱包文件失败", e);
            return Optional.empty();
        }
    }

    /**
     * 从文件加载钱包
     *
     * @param walletFilePath 钱包文件路径
     * @param password 密码
     * @return 包含钱包信息的Optional
     */
    public Optional<WalletInfo> loadWalletFromFile(String walletFilePath, String password) {
        try {
            Credentials credentials = WalletUtils.loadCredentials(password, walletFilePath);
            ECKeyPair keyPair = credentials.getEcKeyPair();

            return Optional.of(createWalletInfo(keyPair));
        } catch (IOException | CipherException e) {
            logger.error("从文件加载钱包失败", e);
            return Optional.empty();
        }
    }

    /**
     * 验证助记词
     *
     * @param mnemonic 助记词
     * @return 是否有效
     */
    public boolean validateMnemonic(String mnemonic) {
        try {
            MnemonicUtils.validateMnemonic(mnemonic);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 从密钥对创建钱包信息对象
     */
    private WalletInfo createWalletInfo(ECKeyPair keyPair) {
        String address = "0x" + Keys.getAddress(keyPair);
        String privateKey = "0x" + keyPair.getPrivateKey().toString(16);
        String publicKey = "0x" + keyPair.getPublicKey().toString(16);

        return new WalletInfo(
            address,
            privateKey,
            publicKey,
            Instant.now()
        );
    }
}
