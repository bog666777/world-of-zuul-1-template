package cn.edu.whut.sept.zuul;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * 在游客数据库中注册本地账号并验证口令，账号名区分大小写.
 *
 * @author 彭鸿伟
 * @version 1.2.0-SNAPSHOT
 */
final class AccountStore {

    /** 每个账号单独生成的随机盐长度. */
    private static final int SALT_BYTES = 16;

    /** 口令派生的迭代次数. */
    private static final int ITERATIONS = 600000;

    /** 口令验证值的位数. */
    private static final int KEY_BITS = 256;

    /** 允许的最短口令长度. */
    private static final int MIN_LENGTH = 8;

    /** 允许的最长口令长度. */
    private static final int MAX_LENGTH = 128;

    /** 游客库包含所有本地账号的索引. */
    private final GameDatabase registry;

    /**
     * 选择当前数据目录的账号索引.
     *
     * @param source 游客数据库
     */
    AccountStore(final GameDatabase source) {
        registry = Objects.requireNonNull(source, "source");
    }

    /**
     * 检查账号名，保留 guest 作为游客身份.
     *
     * @param user 待注册或登录的名称
     * @return 一至三十二个字母、数字、下划线或连字符时返回 true
     */
    static boolean accepts(final String user) {
        return user != null && !"guest".equalsIgnoreCase(user)
                && user.matches("[\\p{L}\\p{Nd}_-]{1,32}");
    }

    /**
     * 检查口令长度及内容，避免保存空白口令和解码失败的字符.
     *
     * @param secret 待读取的输入
     * @return 口令有效时返回 true
     */
    static boolean validPassword(final char[] secret) {
        if (secret == null || secret.length < MIN_LENGTH
                || secret.length > MAX_LENGTH) {
            return false;
        }
        boolean visible = false;
        for (char c : secret) {
            if (Character.isISOControl(c) || c == '\uFFFD') {
                return false;
            }
            visible |= !Character.isSpaceChar(c)
                    && Character.getType(c) != Character.FORMAT;
        }
        return visible;
    }

    /**
     * 注册新账号，重名时保留原验证值和存档标识.
     *
     * @param user 账号名
     * @param secret 由调用方在使用后擦除的口令
     * @return 成功创建账号时返回 true
     * @throws SQLException 如果派生口令或写入账号失败
     */
    boolean register(final String user, final char[] secret)
            throws SQLException {
        if (!accepts(user) || !validPassword(secret)) {
            return false;
        }
        byte[] salt = new byte[SALT_BYTES];
        new SecureRandom().nextBytes(salt);
        String sql = "INSERT INTO local_account "
                + "(username, profile_id, salt, verifier) VALUES (?, ?, ?, ?) "
                + "ON CONFLICT(username) DO NOTHING";
        try (Connection connection = registry.openConnection();
             PreparedStatement write = connection.prepareStatement(sql)) {
            int index = 1;
            write.setString(index++, user);
            write.setString(index++, UUID.randomUUID().toString());
            write.setBytes(index++, salt);
            write.setBytes(index, derive(secret, salt));
            return write.executeUpdate() == 1;
        }
    }

    /**
     * 验证账号及口令，仅在匹配后返回该账号的数据库.
     *
     * @param user 账号名
     * @param secret 待验证的口令
     * @return 身份正确时返回独立数据库，否则返回空值
     * @throws SQLException 如果无法读取账号或验证值
     */
    Optional<GameDatabase> authenticate(final String user,
                                        final char[] secret)
            throws SQLException {
        if (!accepts(user) || !validPassword(secret)) {
            return Optional.empty();
        }
        String sql = "SELECT profile_id, salt, verifier "
                + "FROM local_account WHERE username = ?";
        try (Connection connection = registry.openConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, user);
            try (ResultSet row = query.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                byte[] actual = derive(secret, row.getBytes("salt"));
                boolean valid = MessageDigest.isEqual(actual,
                        row.getBytes("verifier"));
                Arrays.fill(actual, (byte) 0);
                if (!valid) {
                    return Optional.empty();
                }
                UUID id = UUID.fromString(row.getString("profile_id"));
                return Optional.of(registry.profile(id));
            }
        } catch (IllegalArgumentException error) {
            throw new SQLException("Invalid local profile.", error);
        }
    }

    /**
     * 使用 JDK 提供的 PBKDF2 派生固定长度的验证值.
     *
     * @param secret 口令
     * @param salt 账号独立的随机盐
     * @return 派生的验证值
     * @throws SQLException 如果运行环境缺少所需算法
     */
    private byte[] derive(final char[] secret, final byte[] salt)
            throws SQLException {
        PBEKeySpec spec = new PBEKeySpec(secret, salt, ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(
                    "PBKDF2WithHmacSHA256");
            return factory.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException error) {
            throw new SQLException("Cannot verify the password.", error);
        } finally {
            spec.clearPassword();
        }
    }
}
