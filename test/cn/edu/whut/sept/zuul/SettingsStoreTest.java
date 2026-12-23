package cn.edu.whut.sept.zuul;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link SettingsStore} 按设置项保存、读取和采用默认值的行为.
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
final class SettingsStoreTest extends DatabaseTestSupport {

    /** 创建设置读写测试实例，保留首次读取前数据库尚未创建的状态. */
    SettingsStoreTest() {
    }

    /**
     * 使用新的读取对象检查数据库中实际保存的姓名和开关状态.
     *
     * @param name 期望的新游戏默认姓名
     * @param enabled 期望的自动查看物品开关状态
     * @throws SQLException 如果设置读取失败
     */
    private void assertSettings(final String name, final boolean enabled)
            throws SQLException {
        UserSettings actual = new SettingsStore(getDatabase()).load();
        Assertions.assertEquals(name, actual.getPlayerName());
        Assertions.assertEquals(enabled, actual.isAutoLookEnabled());
    }

    /**
     * 验证首次读取采用默认值，单独修改一项时另一项保持不变.
     *
     * @throws SQLException 如果设置读写失败
     */
    @Test
    void testIndependentUpdates() throws SQLException {
        SettingsStore store = new SettingsStore(getDatabase());
        assertSettings("Player", false);
        store.saveAutoLook(true);
        assertSettings("Player", true);
        store.savePlayerName("  小明'O  ");
        assertSettings("小明'O", true);

        UserSettings previous = store.load();
        store.saveAutoLook(false);
        assertSettings("小明'O", false);
        store.savePlayerName("Blair");
        assertSettings("Blair", false);
        Assertions.assertEquals("小明'O", previous.getPlayerName());
        Assertions.assertTrue(previous.isAutoLookEnabled());
    }

    /** 验证空白姓名和含控制字符的姓名在打开数据库前就会被拒绝. */
    @Test
    void testRejectInvalidNames() {
        SettingsStore store = new SettingsStore(getDatabase());
        for (String name : List.of("", "   ", "A\tB", "C\nD")) {
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> store.savePlayerName(name));
        }
        Assertions.assertThrows(NullPointerException.class,
                () -> store.savePlayerName(null));
        Assertions.assertTrue(getDatabase().isMissing());
    }

    /**
     * 验证损坏的设置仅影响本项，读取时不覆盖原始值.
     *
     * @throws SQLException 如果设置读写失败
     */
    @Test
    void testInvalidStoredValues() throws SQLException {
        executeSql("INSERT INTO user_setting VALUES "
                + "('player_name', '  '), ('auto_look', 'TRUE')");
        assertSettings("Player", true);

        new SettingsStore(getDatabase()).savePlayerName("Alex");
        executeSql("UPDATE user_setting SET setting_value='invalid' "
                + "WHERE setting_key='auto_look'");
        assertSettings("Alex", false);
        String query = "SELECT setting_value FROM user_setting "
                + "WHERE setting_key='auto_look'";
        try (Connection connection = getDatabase().openConnection();
             Statement statement = connection.createStatement();
             ResultSet row = statement.executeQuery(query)) {
            Assertions.assertTrue(row.next());
            Assertions.assertEquals("invalid", row.getString(1));
        }
    }
}
