package pl.fanox.simpleeconomy.client;

public class ClientEconomyData {
    private static long balance = 0L;

    private ClientEconomyData() {}

    public static void setBalance(long newBalance) {
        balance = newBalance;
    }

    public static long getBalance() {
        return balance;
    }
}
