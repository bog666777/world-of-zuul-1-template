package cn.edu.whut.sept.zuul;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Objects;

/**
 * 在 SQLite 的 {@code user_setting} 表中读取和保存用户设置.
 *
 * <p>一次查询读取新游戏的玩家姓名和自动查看物品开关。
 * 修改设置时只更新指定的键，保留其他设置和各份游戏存档。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
final class SettingsStore {
    /** 新游戏默认使用的玩家姓名对应的键. */
    private static final String PLAYER_NAME = "player_name";

    /** 自动查看房间物品开关对应的键. */
    private static final String AUTO_LOOK = "auto_look";

    /** 提供游戏数据库连接，读写完成后关闭连接. */
    private final GameDatabase database;

    /**
     * 指定用户设置所在的数据库，实际读写时才打开连接.
     *
     * @param source 游戏使用的数据库
     * @throws NullPointerException 如果数据库为 {@code null}
     */
    SettingsStore(final GameDatabase source) {
        database = Objects.requireNonNull(source, "source");
    }

    /**
     * 读取用户设置，缺失或无效的设置项单独采用默认值.
     *
     * <p>开关以 {@code true} 或 {@code false} 保存。
     * 读取时不区分大小写，不会将默认值写回数据库。
     *
     * @return 当前数据库中的用户设置
     * @throws SQLException 如果无法连接数据库或查询失败
     */
    UserSettings load() throws SQLException {
        String name = UserSettings.DEFAULTS.getPlayerName();
        boolean enabled = UserSettings.DEFAULTS.isAutoLookEnabled();
        String sql = "SELECT setting_key, setting_value FROM user_setting "
                + "WHERE setting_key IN (?, ?)";
        try (Connection connection = database.openConnection();
             PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, PLAYER_NAME);
            query.setString(2, AUTO_LOOK);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    String key = rows.getString("setting_key");
                    String value = rows.getString("setting_value");
                    if (PLAYER_NAME.equals(key)
                            && UserSettings.isValidPlayerName(value)) {
                        name = value;
                    } else if (AUTO_LOOK.equals(key)) {
                        enabled = Boolean.parseBoolean(value);
                    }
                }
            }
        }
        return new UserSettings(name, enabled);
    }

    /**
     * 保存新游戏使用的玩家姓名，保留已有存档中记录的姓名.
     *
     * @param name 玩家提供的姓名
     * @throws NullPointerException 如果姓名为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空白或包含控制字符
     * @throws SQLException 如果数据库访问或设置写入失败
     */
    void savePlayerName(final String name) throws SQLException {
        writeSetting(PLAYER_NAME, UserSettings.normalizePlayerName(name));
    }

    /**
     * 保存自动查看物品的开关状态，保留用户设置中的玩家姓名.
     *
     * @param enabled 是否开启自动查看物品功能
     * @throws SQLException 如果数据库访问或设置写入失败
     */
    void saveAutoLook(final boolean enabled) throws SQLException {
        writeSetting(AUTO_LOOK, Boolean.toString(enabled));
    }

    /**
     * 使用一条语句新增设置或更新同名设置的值.
     *
     * @param key 设置项的键
     * @param value 要保存的值
     * @throws SQLException 如果写入失败或未写入预期的一条记录
     */
    private void writeSetting(final String key, final String value)
            throws SQLException {
        String sql = "INSERT INTO user_setting (setting_key, setting_value) "
                + "VALUES (?, ?) ON CONFLICT(setting_key) DO UPDATE SET "
                + "setting_value = excluded.setting_value";
        try (Connection connection = database.openConnection();
             PreparedStatement update = connection.prepareStatement(sql)) {
            update.setString(1, key);
            update.setString(2, value);
            if (update.executeUpdate() != 1) {
                throw new SQLException("Expected to save one setting.");
            }
        }
    }
}
