package cn.edu.whut.sept.zuul;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 验证 {@link GameDatabase} 的初始化、连接约束及数据库兼容性检查.
 *
 * @author 彭鸿伟
 * @version 1.3.0
 */
final class GameDatabaseTest extends DatabaseTestSupport {

    /** 创建数据库初始化测试实例，首次连接由各用例自行触发. */
    GameDatabaseTest() {
    }

    /**
     * 验证首次连接时创建五张表，重新连接后保留已有设置.
     *
     * @throws SQLException 如果初始化或查询失败
     */
    @Test
    void testCreateAndReopen() throws SQLException {
        GameDatabase database = getDatabase();
        Assertions.assertTrue(database.isMissing());
        SettingsStore store = new SettingsStore(database);
        store.savePlayerName("Alex");
        Assertions.assertFalse(database.isMissing());

        Set<String> tables = new HashSet<>();
        String query = "SELECT name FROM sqlite_schema WHERE type='table'";
        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(query)) {
            Assertions.assertTrue(connection.getAutoCommit());
            while (rows.next()) {
                tables.add(rows.getString(1));
            }
        }
        Assertions.assertEquals(Set.of("game_save", "saved_room",
                "room_history", "item_location", "user_setting",
                "local_account"), tables);
        Assertions.assertEquals("Alex", store.load().getPlayerName());
    }

    /**
     * 验证后续连接仍启用外键检查，禁止创建没有所属存档的房间记录.
     *
     * @throws SQLException 如果初始化失败
     */
    @Test
    void testForeignKeyOnNewConnection() throws SQLException {
        new SettingsStore(getDatabase()).load();
        try (Connection connection = getDatabase().openConnection();
             Statement statement = connection.createStatement()) {
            String insert = "INSERT INTO saved_room (slot, room_id) "
                    + "VALUES ('missing', 'outside')";
            Assertions.assertThrows(SQLException.class,
                    () -> statement.executeUpdate(insert));
        }
    }

    /**
     * 验证表结构版本相同但应用标识不同的数据库也会被拒绝.
     *
     * @throws SQLException 如果设置标识失败
     */
    @Test
    void testDifferentApplication() throws SQLException {
        executeSql("PRAGMA application_id = 1");
        Assertions.assertThrows(SQLException.class,
                getDatabase()::openConnection);
    }

    /**
     * 验证拒绝不支持的表结构版本，防止重新初始化已有数据库.
     *
     * @throws SQLException 如果设置版本失败
     */
    @Test
    void testUnsupportedSchemaVersion() throws SQLException {
        executeSql("PRAGMA user_version = 999");
        Assertions.assertThrows(SQLException.class,
                getDatabase()::openConnection);
    }

    /**
     * 验证不会将其他应用的数据库当成空数据库初始化.
     *
     * @param directory 存放其他应用数据的临时目录
     * @throws SQLException 如果创建或查询测试表失败
     */
    @Test
    void testUnrelatedDatabase(@TempDir final Path directory)
            throws SQLException {
        Path file = directory.resolve("other.db");
        GameDatabase other = new GameDatabase(file);
        String url = "jdbc:sqlite:" + file.toUri().toASCIIString();
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE notes (text TEXT)");
            Assertions.assertThrows(SQLException.class, other::openConnection);
            try (ResultSet rows = statement.executeQuery(
                    "SELECT name FROM sqlite_schema WHERE type='table'")) {
                Assertions.assertTrue(rows.next());
                Assertions.assertEquals("notes", rows.getString(1));
                Assertions.assertFalse(rows.next());
            }
        }
    }
}
