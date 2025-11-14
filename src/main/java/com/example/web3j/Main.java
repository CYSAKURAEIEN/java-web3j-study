package com.example.web3j;

import com.example.web3j.model.TransactionResult;
import com.example.web3j.model.WalletBalance;
import com.example.web3j.model.WalletInfo;
import com.example.web3j.service.WalletService;
import com.example.web3j.util.NetworkConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.Scanner;

/**
 * 主程序 - 演示Web3j钱包功能
 * 使用Java 21特性：Text Blocks、Pattern Matching、Switch表达式等
 */
public class Main {
    private static final Logger logger = LoggerFactory.getLogger(Main.class);
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("""
            ╔═══════════════════════════════════════════╗
            ║   Java Web3j 钱包学习项目 (Java 21)      ║
            ║   演示以太坊钱包的基本功能                ║
            ╚═══════════════════════════════════════════╝
            """);

        // 选择网络
        NetworkConfig network = selectNetwork();
        System.out.println("已选择: " + network.getDisplayName());
        System.out.println("描述: " + network.getDescription());

        // 创建钱包服务
        try (WalletService walletService = new WalletService(network.getRpcUrl())) {

            // 检查连接
            if (!walletService.isConnected()) {
                System.err.println("无法连接到以太坊节点，请检查配置");
                return;
            }

            System.out.println("✓ 已成功连接到网络");

            // 显示网络信息
            walletService.getNetworkVersion().ifPresent(version ->
                System.out.println("网络版本: " + version));

            walletService.getCurrentBlockNumber().ifPresent(blockNumber ->
                System.out.println("当前区块: " + blockNumber));

            // 主菜单循环
            boolean running = true;
            WalletInfo currentWallet = null;

            while (running) {
                System.out.println("\n" + """
                    请选择操作:
                    1. 创建新钱包
                    2. 从私钥导入钱包
                    3. 从助记词导入钱包
                    4. 生成助记词
                    5. 查询余额
                    6. 发送交易
                    7. 查询交易
                    8. 显示当前钱包信息
                    0. 退出
                    """);

                System.out.print("请输入选项: ");
                String choice = scanner.nextLine().trim();

                // 使用Switch表达式 - Java 21特性
                running = switch (choice) {
                    case "1" -> {
                        currentWallet = createWallet(walletService);
                        yield true;
                    }
                    case "2" -> {
                        currentWallet = importFromPrivateKey(walletService);
                        yield true;
                    }
                    case "3" -> {
                        currentWallet = importFromMnemonic(walletService);
                        yield true;
                    }
                    case "4" -> {
                        generateMnemonic(walletService);
                        yield true;
                    }
                    case "5" -> {
                        queryBalance(walletService, currentWallet);
                        yield true;
                    }
                    case "6" -> {
                        sendTransaction(walletService, currentWallet);
                        yield true;
                    }
                    case "7" -> {
                        queryTransaction(walletService);
                        yield true;
                    }
                    case "8" -> {
                        displayWalletInfo(currentWallet);
                        yield true;
                    }
                    case "0" -> {
                        System.out.println("感谢使用，再见!");
                        yield false;
                    }
                    default -> {
                        System.out.println("无效的选项，请重试");
                        yield true;
                    }
                };
            }

        } catch (Exception e) {
            logger.error("程序运行出错", e);
            System.err.println("程序运行出错: " + e.getMessage());
        }
    }

    /**
     * 选择网络
     */
    private static NetworkConfig selectNetwork() {
        System.out.println("\n请选择网络:");
        NetworkConfig[] networks = NetworkConfig.values();

        for (int i = 0; i < networks.length; i++) {
            System.out.printf("%d. %s - %s%n",
                i + 1,
                networks[i].getDisplayName(),
                networks[i].getDescription()
            );
        }

        System.out.print("请输入选项 (默认: Ganache): ");
        String input = scanner.nextLine().trim();

        if (input.isEmpty()) {
            return NetworkConfig.GANACHE;
        }

        try {
            int index = Integer.parseInt(input) - 1;
            if (index >= 0 && index < networks.length) {
                return networks[index];
            }
        } catch (NumberFormatException e) {
            // 忽略
        }

        System.out.println("无效选项，使用默认网络");
        return NetworkConfig.GANACHE;
    }

    /**
     * 创建新钱包
     */
    private static WalletInfo createWallet(WalletService walletService) {
        System.out.println("\n正在创建新钱包...");

        return walletService.createWallet()
            .map(wallet -> {
                System.out.println("✓ 钱包创建成功!");
                displayWalletInfo(wallet);

                // 询问是否保存
                System.out.print("\n是否保存到文件? (y/n): ");
                if (scanner.nextLine().trim().equalsIgnoreCase("y")) {
                    saveWalletToFile(walletService, wallet);
                }

                return wallet;
            })
            .orElseGet(() -> {
                System.err.println("✗ 钱包创建失败");
                return null;
            });
    }

    /**
     * 从私钥导入钱包
     */
    private static WalletInfo importFromPrivateKey(WalletService walletService) {
        System.out.print("\n请输入私钥: ");
        String privateKey = scanner.nextLine().trim();

        return walletService.importFromPrivateKey(privateKey)
            .map(wallet -> {
                System.out.println("✓ 钱包导入成功!");
                displayWalletInfo(wallet);
                return wallet;
            })
            .orElseGet(() -> {
                System.err.println("✗ 钱包导入失败，请检查私钥是否正确");
                return null;
            });
    }

    /**
     * 从助记词导入钱包
     */
    private static WalletInfo importFromMnemonic(WalletService walletService) {
        System.out.print("\n请输入助记词: ");
        String mnemonic = scanner.nextLine().trim();

        if (!walletService.validateMnemonic(mnemonic)) {
            System.err.println("✗ 助记词无效");
            return null;
        }

        System.out.print("请输入密码 (可选，直接回车跳过): ");
        String password = scanner.nextLine().trim();

        return walletService.importFromMnemonic(mnemonic, password)
            .map(wallet -> {
                System.out.println("✓ 钱包导入成功!");
                displayWalletInfo(wallet);
                return wallet;
            })
            .orElseGet(() -> {
                System.err.println("✗ 钱包导入失败");
                return null;
            });
    }

    /**
     * 生成助记词
     */
    private static void generateMnemonic(WalletService walletService) {
        String mnemonic = walletService.generateMnemonic();
        System.out.println("\n生成的助记词:");
        System.out.println("─────────────────────────────────────────");
        System.out.println(mnemonic);
        System.out.println("─────────────────────────────────────────");
        System.out.println("⚠ 请妥善保管助记词，不要泄露给他人!");
    }

    /**
     * 保存钱包到文件
     */
    private static void saveWalletToFile(WalletService walletService, WalletInfo wallet) {
        System.out.print("请输入加密密码: ");
        String password = scanner.nextLine().trim();

        System.out.print("请输入保存目录 (默认: ./wallets): ");
        String directory = scanner.nextLine().trim();
        if (directory.isEmpty()) {
            directory = "./wallets";
        }

        walletService.saveWalletToFile(wallet, password, directory)
            .ifPresentOrElse(
                path -> System.out.println("✓ 钱包已保存到: " + path),
                () -> System.err.println("✗ 保存失败")
            );
    }

    /**
     * 查询余额
     */
    private static void queryBalance(WalletService walletService, WalletInfo wallet) {
        String address;

        if (wallet != null) {
            System.out.print("\n查询当前钱包余额? (y/n, 默认y): ");
            String choice = scanner.nextLine().trim();
            if (choice.isEmpty() || choice.equalsIgnoreCase("y")) {
                address = wallet.address();
            } else {
                System.out.print("请输入要查询的地址: ");
                address = scanner.nextLine().trim();
            }
        } else {
            System.out.print("\n请输入要查询的地址: ");
            address = scanner.nextLine().trim();
        }

        walletService.getBalance(address)
            .map(WalletBalance::format)
            .ifPresentOrElse(
                System.out::println,
                () -> System.err.println("✗ 查询余额失败")
            );
    }

    /**
     * 发送交易
     */
    private static void sendTransaction(WalletService walletService, WalletInfo wallet) {
        if (wallet == null) {
            System.err.println("✗ 请先创建或导入钱包");
            return;
        }

        System.out.print("\n接收方地址: ");
        String toAddress = scanner.nextLine().trim();

        System.out.print("发送金额 (ETH): ");
        String amountStr = scanner.nextLine().trim();

        try {
            BigDecimal amount = new BigDecimal(amountStr);

            System.out.println("\n正在发送交易...");
            walletService.sendTransaction(wallet, toAddress, amount)
                .thenCompose(result -> {
                    System.out.println(result.formatResult());

                    // 如果是Pending状态，等待确认
                    if (result instanceof TransactionResult.Pending pending) {
                        System.out.println("等待交易确认...");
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
                    System.err.println("✗ 交易过程出错: " + e.getMessage());
                    return null;
                })
                .join(); // 等待完成

        } catch (NumberFormatException e) {
            System.err.println("✗ 无效的金额格式");
        }
    }

    /**
     * 查询交易
     */
    private static void queryTransaction(WalletService walletService) {
        System.out.print("\n请输入交易哈希: ");
        String txHash = scanner.nextLine().trim();

        walletService.getTransaction(txHash)
            .map(TransactionResult::formatResult)
            .ifPresentOrElse(
                System.out::println,
                () -> System.err.println("✗ 未找到交易")
            );
    }

    /**
     * 显示钱包信息
     */
    private static void displayWalletInfo(WalletInfo wallet) {
        if (wallet == null) {
            System.out.println("当前没有加载钱包");
            return;
        }

        // 使用Text Block格式化输出 - Java 21特性
        System.out.println("""

            ╔═══════════════════════════════════════════════════════════════════════╗
            ║                         钱包信息                                      ║
            ╠═══════════════════════════════════════════════════════════════════════╣
            ║ 地址: %-63s ║
            ║ 创建时间: %-59s ║
            ╚═══════════════════════════════════════════════════════════════════════╝

            ⚠ 私钥已隐藏，请通过安全方式查看
            """.formatted(
            wallet.address(),
            wallet.createdAt().toString()
        ));
    }
}
