# Java Web3j 钱包学习项目

一个使用 Java 21 和 Web3j 开发的以太坊钱包学习项目，展示了如何使用最新的 Java 特性来开发区块链应用。

## 项目特点

### 使用的 Java 21 新特性

- **Record 类** - 用于不可变数据模型（WalletInfo, WalletBalance, TransactionResult）
- **Sealed 接口** - 限制类型层次结构（TransactionResult）
- **Pattern Matching** - 增强的类型匹配和解构
- **Switch 表达式** - 更简洁的条件处理
- **Text Blocks** - 多行字符串字面量
- **Virtual Threads (Project Loom)** - 轻量级并发
- **紧凑构造器** - Record 类的输入验证

### 核心功能

- 创建新钱包
- 从私钥导入钱包
- 从助记词导入钱包
- 生成和验证助记词
- 查询钱包余额
- 发送以太币交易
- 查询交易状态
- 钱包文件的加密保存和加载
- 网络连接管理

## 项目结构

```
src/
├── main/
│   ├── java/com/example/web3j/
│   │   ├── Main.java                          # 主程序入口
│   │   ├── model/                             # 数据模型
│   │   │   ├── WalletInfo.java                # 钱包信息 (Record)
│   │   │   ├── WalletBalance.java             # 余额信息 (Record)
│   │   │   └── TransactionResult.java         # 交易结果 (Sealed Interface)
│   │   ├── wallet/                            # 钱包管理
│   │   │   └── WalletManager.java             # 钱包管理器
│   │   ├── transaction/                       # 交易管理
│   │   │   └── TransactionManager.java        # 交易管理器
│   │   ├── service/                           # 服务层
│   │   │   └── WalletService.java             # 统一服务接口
│   │   ├── util/                              # 工具类
│   │   │   └── NetworkConfig.java             # 网络配置
│   │   └── examples/                          # 示例代码
│   │       └── QuickStartExample.java         # 快速开始示例
│   └── resources/
│       └── logback.xml                        # 日志配置
└── test/
    └── java/com/example/web3j/
        ├── WalletManagerTest.java             # 钱包管理器测试
        └── TransactionResultTest.java         # 交易结果测试
```

## 环境要求

- Java 21 或更高版本
- Maven 3.8+
- 以太坊节点（Ganache、Infura、或本地节点）

## 快速开始

### 1. 克隆项目

```bash
git clone <repository-url>
cd java-web3j-study
```

### 2. 编译项目

```bash
mvn clean compile
```

### 3. 运行测试

```bash
mvn test
```

### 4. 运行主程序

```bash
mvn exec:java -Dexec.mainClass="com.example.web3j.Main"
```

### 5. 运行快速开始示例

```bash
mvn exec:java -Dexec.mainClass="com.example.web3j.examples.QuickStartExample"
```

## 使用示例

### 创建钱包

```java
try (WalletService walletService = new WalletService("http://localhost:7545")) {
    // 创建新钱包
    WalletInfo wallet = walletService.createWallet()
        .orElseThrow(() -> new RuntimeException("创建钱包失败"));

    System.out.println("钱包地址: " + wallet.address());
}
```

### 从助记词导入钱包

```java
// 生成助记词
String mnemonic = walletService.generateMnemonic();

// 从助记词导入
WalletInfo wallet = walletService.importFromMnemonic(mnemonic, "")
    .orElseThrow(() -> new RuntimeException("导入失败"));
```

### 查询余额

```java
WalletBalance balance = walletService.getBalance(wallet.address())
    .orElseThrow(() -> new RuntimeException("查询失败"));

System.out.println(balance.format());
```

### 发送交易

```java
BigDecimal amount = new BigDecimal("0.1");

walletService.sendTransaction(wallet, toAddress, amount)
    .thenCompose(result -> {
        System.out.println(result.formatResult());

        // 等待确认
        if (result instanceof TransactionResult.Pending pending) {
            return walletService.waitForTransactionReceipt(
                pending.transactionHash(), 20
            );
        }
        return CompletableFuture.completedFuture(result);
    })
    .thenAccept(finalResult -> {
        System.out.println("最终结果: " + finalResult.formatResult());
    })
    .join();
```

### 使用 Pattern Matching

```java
// 使用 Switch 表达式处理不同类型的交易结果
String status = switch (result) {
    case TransactionResult.Success(var hash, var from, var to, _, _, _, var blockNumber) ->
        "交易成功! 区块: #" + blockNumber;

    case TransactionResult.Pending(var hash, _, _, _) ->
        "交易等待确认: " + hash;

    case TransactionResult.Failed(_, var error, _) ->
        "交易失败: " + error;
};
```

## Java 21 特性详解

### Record 类

Record 提供了创建不可变数据类的简洁语法：

```java
public record WalletInfo(
    String address,
    String privateKey,
    String publicKey,
    Instant createdAt
) {
    // 紧凑构造器 - 输入验证
    public WalletInfo {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException("Address cannot be null or blank");
        }
        if (!address.startsWith("0x")) {
            address = "0x" + address;
        }
    }
}
```

### Sealed 接口

Sealed 接口限制了可以实现它的类型：

```java
public sealed interface TransactionResult
    permits TransactionResult.Success,
            TransactionResult.Pending,
            TransactionResult.Failed {

    record Success(...) implements TransactionResult {}
    record Pending(...) implements TransactionResult {}
    record Failed(...) implements TransactionResult {}
}
```

### Pattern Matching with Switch

增强的 Switch 表达式支持模式匹配：

```java
return switch (this) {
    case Success(var hash, var from, var to, var value, var gasUsed, _, var blockNumber) ->
        "交易成功: " + hash;

    case Pending(var hash, _, _, _) ->
        "等待确认: " + hash;

    case Failed(_, var error, _) ->
        "交易失败: " + error;
};
```

### Text Blocks

多行字符串字面量：

```java
String help = """
    钱包操作菜单:
    1. 创建钱包
    2. 导入钱包
    3. 查询余额
    """;
```

### Virtual Threads

轻量级并发：

```java
return CompletableFuture.supplyAsync(() -> {
    // 执行异步操作
    return sendTransaction();
}, Thread.ofVirtual().factory()); // 使用虚拟线程
```

## 配置

### 网络配置

在 `NetworkConfig.java` 中配置不同的以太坊网络：

```java
public enum NetworkConfig {
    MAINNET("以太坊主网", "https://mainnet.infura.io/v3/YOUR_API_KEY", 1L),
    SEPOLIA("Sepolia测试网", "https://sepolia.infura.io/v3/YOUR_API_KEY", 11155111L),
    GANACHE("Ganache", "http://localhost:7545", 1337L);
}
```

### 日志配置

日志配置位于 `src/main/resources/logback.xml`。

## 测试

项目包含完整的单元测试：

```bash
# 运行所有测试
mvn test

# 运行特定测试
mvn test -Dtest=WalletManagerTest
```

## 安全注意事项

1. **私钥安全**: 永远不要将私钥提交到版本控制系统
2. **助记词保护**: 助记词等同于私钥，需要妥善保管
3. **测试网络**: 开发时使用测试网络（Sepolia、Ganache）
4. **密码强度**: 使用强密码加密钱包文件
5. **代码审计**: 生产环境使用前进行安全审计

## 常见问题

### 1. 连接失败

确保以太坊节点正在运行：

```bash
# 启动 Ganache
ganache-cli
```

### 2. 编译错误

确保使用 Java 21：

```bash
java -version
# 输出应该显示 Java 21
```

### 3. 依赖下载慢

配置 Maven 国内镜像源（settings.xml）。

## 依赖项

- Web3j 4.11.3 - 以太坊 Java 库
- SLF4J 2.0.9 - 日志门面
- Logback 1.4.14 - 日志实现
- JUnit 5.10.1 - 测试框架

## 学习资源

- [Web3j 官方文档](https://docs.web3j.io/)
- [以太坊官方文档](https://ethereum.org/en/developers/docs/)
- [Java 21 新特性](https://openjdk.org/projects/jdk/21/)
- [Solidity 文档](https://docs.soliditylang.org/)

## 贡献

欢迎提交 Issue 和 Pull Request！

## 许可证

MIT License

## 作者

Java Web3j Study Project

---

**免责声明**: 本项目仅用于学习目的，不应直接用于生产环境。使用前请进行充分的测试和安全审计。
