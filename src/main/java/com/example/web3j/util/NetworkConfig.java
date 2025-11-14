package com.example.web3j.util;

/**
 * 网络配置 - 使用Java 21的枚举特性
 * 包含常用的以太坊网络配置
 */
public enum NetworkConfig {
    MAINNET("以太坊主网", "https://mainnet.infura.io/v3/YOUR_API_KEY", 1L),
    SEPOLIA("Sepolia测试网", "https://sepolia.infura.io/v3/YOUR_API_KEY", 11155111L),
    GOERLI("Goerli测试网", "https://goerli.infura.io/v3/YOUR_API_KEY", 5L),
    LOCAL("本地网络", "http://localhost:8545", 1337L),
    GANACHE("Ganache", "http://localhost:7545", 1337L);

    private final String displayName;
    private final String rpcUrl;
    private final long chainId;

    NetworkConfig(String displayName, String rpcUrl, long chainId) {
        this.displayName = displayName;
        this.rpcUrl = rpcUrl;
        this.chainId = chainId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getRpcUrl() {
        return rpcUrl;
    }

    public long getChainId() {
        return chainId;
    }

    /**
     * 使用自定义API密钥
     */
    public String getRpcUrl(String apiKey) {
        return rpcUrl.replace("YOUR_API_KEY", apiKey);
    }

    /**
     * 使用Switch表达式获取网络描述 - Java 21特性
     */
    public String getDescription() {
        return switch (this) {
            case MAINNET -> "以太坊主网，用于真实交易";
            case SEPOLIA -> "Sepolia测试网，推荐用于测试";
            case GOERLI -> "Goerli测试网，较旧的测试网络";
            case LOCAL -> "本地开发网络";
            case GANACHE -> "Ganache本地测试网络";
        };
    }

    /**
     * 判断是否为测试网络
     */
    public boolean isTestNetwork() {
        return this != MAINNET;
    }
}
