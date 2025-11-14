package com.example.web3j;

import com.example.web3j.model.WalletInfo;
import com.example.web3j.wallet.WalletManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 钱包管理器测试
 * 使用JUnit 5进行测试
 */
@DisplayName("钱包管理器测试")
class WalletManagerTest {

    private WalletManager walletManager;

    @BeforeEach
    void setUp() {
        walletManager = new WalletManager();
    }

    @Test
    @DisplayName("应该成功创建新钱包")
    void shouldCreateWalletSuccessfully() {
        // When
        Optional<WalletInfo> walletOpt = walletManager.createWallet();

        // Then
        assertTrue(walletOpt.isPresent(), "钱包应该创建成功");

        WalletInfo wallet = walletOpt.get();
        assertNotNull(wallet.address(), "地址不应为null");
        assertNotNull(wallet.privateKey(), "私钥不应为null");
        assertNotNull(wallet.publicKey(), "公钥不应为null");
        assertNotNull(wallet.createdAt(), "创建时间不应为null");

        assertTrue(wallet.address().startsWith("0x"), "地址应该以0x开头");
        assertEquals(42, wallet.address().length(), "地址长度应该为42");
    }

    @Test
    @DisplayName("应该成功从私钥导入钱包")
    void shouldImportWalletFromPrivateKey() {
        // Given - 先创建一个钱包获取私钥
        WalletInfo originalWallet = walletManager.createWallet()
            .orElseThrow(() -> new RuntimeException("创建原始钱包失败"));

        String privateKey = originalWallet.privateKey();

        // When - 使用相同的私钥导入
        Optional<WalletInfo> importedWalletOpt = walletManager
            .importFromPrivateKey(privateKey);

        // Then
        assertTrue(importedWalletOpt.isPresent(), "应该成功导入钱包");

        WalletInfo importedWallet = importedWalletOpt.get();
        assertEquals(
            originalWallet.address(),
            importedWallet.address(),
            "导入的钱包地址应该与原始钱包相同"
        );
    }

    @Test
    @DisplayName("应该成功生成助记词")
    void shouldGenerateMnemonic() {
        // When
        String mnemonic = walletManager.generateMnemonic();

        // Then
        assertNotNull(mnemonic, "助记词不应为null");
        assertFalse(mnemonic.isBlank(), "助记词不应为空");

        // 助记词应该包含多个单词（用空格分隔）
        String[] words = mnemonic.split("\\s+");
        assertTrue(words.length >= 12, "助记词应该至少包含12个单词");
    }

    @Test
    @DisplayName("应该成功验证有效的助记词")
    void shouldValidateCorrectMnemonic() {
        // Given
        String mnemonic = walletManager.generateMnemonic();

        // When
        boolean isValid = walletManager.validateMnemonic(mnemonic);

        // Then
        assertTrue(isValid, "生成的助记词应该是有效的");
    }

    @Test
    @DisplayName("应该拒绝无效的助记词")
    void shouldRejectInvalidMnemonic() {
        // Given
        String invalidMnemonic = "invalid mnemonic words here";

        // When
        boolean isValid = walletManager.validateMnemonic(invalidMnemonic);

        // Then
        assertFalse(isValid, "无效的助记词应该被拒绝");
    }

    @Test
    @DisplayName("应该成功从助记词导入钱包")
    void shouldImportWalletFromMnemonic() {
        // Given
        String mnemonic = walletManager.generateMnemonic();

        // When
        Optional<WalletInfo> walletOpt = walletManager
            .importFromMnemonic(mnemonic, "");

        // Then
        assertTrue(walletOpt.isPresent(), "应该成功从助记词导入钱包");

        WalletInfo wallet = walletOpt.get();
        assertNotNull(wallet.address(), "地址不应为null");
        assertTrue(wallet.address().startsWith("0x"), "地址应该以0x开头");
    }

    @Test
    @DisplayName("使用相同助记词和密码应该生成相同的钱包")
    void shouldGenerateSameWalletWithSameMnemonicAndPassword() {
        // Given
        String mnemonic = walletManager.generateMnemonic();
        String password = "test-password";

        // When
        WalletInfo wallet1 = walletManager
            .importFromMnemonic(mnemonic, password)
            .orElseThrow();

        WalletInfo wallet2 = walletManager
            .importFromMnemonic(mnemonic, password)
            .orElseThrow();

        // Then
        assertEquals(
            wallet1.address(),
            wallet2.address(),
            "相同助记词和密码应该生成相同的地址"
        );
    }

    @Test
    @DisplayName("Record的紧凑构造器应该验证输入")
    void shouldValidateInputInRecordConstructor() {
        // When & Then
        assertThrows(
            IllegalArgumentException.class,
            () -> new WalletInfo(null, "key", "pub", java.time.Instant.now()),
            "应该拒绝null地址"
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new WalletInfo("", "key", "pub", java.time.Instant.now()),
            "应该拒绝空地址"
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> new WalletInfo("0x123", null, "pub", java.time.Instant.now()),
            "应该拒绝null私钥"
        );
    }

    @Test
    @DisplayName("toSecure方法应该隐藏私钥")
    void shouldHidePrivateKeyInSecureVersion() {
        // Given
        WalletInfo wallet = walletManager.createWallet().orElseThrow();

        // When
        WalletInfo secureWallet = wallet.toSecure();

        // Then
        assertEquals(wallet.address(), secureWallet.address(), "地址应该相同");
        assertEquals("***HIDDEN***", secureWallet.privateKey(), "私钥应该被隐藏");
        assertNotEquals(wallet.privateKey(), secureWallet.privateKey(), "私钥应该不同");
    }
}
