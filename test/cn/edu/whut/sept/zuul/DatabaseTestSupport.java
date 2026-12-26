package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Random;
import java.util.Scanner;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * 为存档、用户设置及命令测试提供用例间隔离的 SQLite 数据库.
 *
 * <p>由 JUnit 管理临时目录，文件路径包含中文、空格和井号。
 * 只传入数据库文件路径，由游戏在需要时创建目录和数据表。
 *
 * @author 彭鸿伟
 * @version 1.3.0
 */
abstract class DatabaseTestSupport {

    /** 本次用例专用的数据库，游戏与测试共享同一个文件. */
    private GameDatabase database;

    /** 供子类构造测试实例，数据库路径在执行每个用例前由 JUnit 提供. */
    DatabaseTestSupport() {
    }

    /**
     * 为每个用例指定独立的数据库路径.
     *
     * @param directory 由 JUnit 创建并在测试结束后清理的目录
     */
    @BeforeEach
    final void prepareDatabase(@TempDir final Path directory) {
        Path file = directory.resolve("校园 #1").resolve("zuul.db");
        database = new GameDatabase(file);
    }

    /**
     * 获取当前用例的数据库，避免访问玩家的游戏数据.
     *
     * @return 当前用例使用的数据库
     */
    final GameDatabase getDatabase() {
        return database;
    }

    /**
     * 比较完整的游戏进度，同时核对移动历史、背包及房间内物品的顺序.
     *
     * @param expected 操作前保存的快照
     * @param actual 操作后读取或重新创建的快照
     */
    static void assertSnapshotEquals(final GameSnapshot expected,
                                     final GameSnapshot actual) {
        Assertions.assertEquals(expected.getPlayerName(),
                actual.getPlayerName());
        Assertions.assertEquals(expected.getCurrentRoomId(),
                actual.getCurrentRoomId());
        Assertions.assertEquals(expected.getMaxWeightInGrams(),
                actual.getMaxWeightInGrams());
        Assertions.assertEquals(expected.getRoomHistory(),
                actual.getRoomHistory());
        Assertions.assertEquals(expected.getInventory(),
                actual.getInventory());
        Assertions.assertEquals(expected.isLockerOpen(),
                actual.isLockerOpen());
        Assertions.assertEquals(expected.getRoomItems(),
                actual.getRoomItems());
    }

    /**
     * 执行固定的测试语句，构造异常数据或模拟写入失败.
     *
     * @param sql 不含用户输入的测试语句
     * @throws SQLException 如果数据库操作失败
     */
    final void executeSql(final String sql) throws SQLException {
        try (Connection connection = database.openConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /**
     * 在同一临时目录内重启游戏，依次输入各行并收集输出.
     *
     * @param lines 每行一条输入，可包含空行
     * @return 将换行符统一为 LF 的游戏输出
     */
    final String session(final String... lines) {
        ByteArrayOutputStream log = new ByteArrayOutputStream();
        try (Scanner input = new Scanner(String.join("\n", lines));
             PrintStream output = new PrintStream(log, true,
                     StandardCharsets.UTF_8)) {
            Game game = new Game(new CommandWords(), input, output,
                    new Random(0), database);
            game.loadSettings();
            game.play();
        }
        return log.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
