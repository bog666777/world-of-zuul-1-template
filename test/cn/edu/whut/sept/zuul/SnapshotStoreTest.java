package cn.edu.whut.sept.zuul;

import java.sql.SQLException;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link SnapshotStore} 的存档读写、事务回滚及数据完整性检查.
 *
 * <p>使用实际地图和玩家生成快照，重新连接后核对存档中的全部数据。
 *
 * @author 彭鸿伟
 * @version 1.3.0
 */
final class SnapshotStoreTest extends DatabaseTestSupport {

    /** 当前用例独立使用的校园地图. */
    private final Campus campus;

    /** 姓名含中文和单引号，用于验证参数绑定及文本恢复. */
    private final Player player;

    /** 为存档测试创建独立的地图和带有特殊字符姓名的玩家. */
    SnapshotStoreTest() {
        campus = new Campus(new Random(0));
        player = new Player("小明'O", campus.getStartingRoom());
    }

    /**
     * 创建含重复移动记录、两件随身物品和空房间的快照.
     *
     * @return 玩家从正门经讲堂返回正门，再经实验室和办公室回到实验室的进度
     */
    private GameSnapshot visitLab() {
        player.takeItem("key");
        player.takeItem("map");
        player.tryMove("east");
        player.tryMove("west");
        player.tryMove("south");
        player.tryMove("east");
        player.tryMove("west");
        return GameSnapshot.capture(campus, player);
    }

    /**
     * 验证空存档、带引号的存档名及各项数据在重新连接后的恢复结果.
     *
     * @throws SQLException 如果存档读写失败
     */
    @Test
    void testRoundTrip() throws SQLException {
        String slot = "实验'O";
        SnapshotStore store = new SnapshotStore(getDatabase(), slot);
        Assertions.assertTrue(store.load().isEmpty());
        GameSnapshot saved = visitLab();
        store.save(saved);

        SnapshotStore reopened = new SnapshotStore(getDatabase(), slot);
        GameSnapshot actual = reopened.load().orElseThrow();
        assertSnapshotEquals(saved, actual);
        Assertions.assertEquals(List.of("brass_key", "campus_map"),
                actual.getInventory());
        Assertions.assertEquals(List.of("office", "lab",
                "outside", "theater", "outside"),
                actual.getRoomHistory());
        Assertions.assertEquals(List.of("umbrella_1"),
                actual.getRoomItems().get("outside"));
    }

    /**
     * 验证覆盖同名存档清除旧记录，保留其他存档及用户设置.
     *
     * @throws SQLException 如果存档或设置读写失败
     */
    @Test
    void testReplaceOnlyOneSlot() throws SQLException {
        SnapshotStore first = new SnapshotStore(getDatabase(), "Lab");
        SnapshotStore second = new SnapshotStore(getDatabase(), "lab");
        SettingsStore settings = new SettingsStore(getDatabase());
        settings.savePlayerName("Blair");
        GameSnapshot start = GameSnapshot.capture(campus, player);
        GameSnapshot lab = visitLab();
        first.save(lab);
        second.save(lab);

        first.save(start);
        assertSnapshotEquals(start, first.load().orElseThrow());
        assertSnapshotEquals(lab, second.load().orElseThrow());
        Assertions.assertEquals("Blair", settings.load().getPlayerName());
    }

    /**
     * 验证写入最后一组移动记录时发生异常，原存档仍完整且可重试.
     *
     * @throws SQLException 如果准备数据、检查原存档或重试失败
     */
    @Test
    void testRollbackAndRetry() throws SQLException {
        SnapshotStore store = new SnapshotStore(getDatabase(), "trip");
        GameSnapshot previous = visitLab();
        store.save(previous);
        player.dropItem("map");
        player.tryMove("east");
        GameSnapshot next = GameSnapshot.capture(campus, player);

        // 让最后一条历史记录写入失败，此时新房间和物品已经写入事务。
        executeSql("CREATE TRIGGER stop_history BEFORE INSERT "
                + "ON room_history WHEN NEW.position = 5 "
                + "BEGIN SELECT RAISE(ABORT, 'interrupted'); END");
        Assertions.assertThrows(SQLException.class, () -> store.save(next));
        assertSnapshotEquals(previous, store.load().orElseThrow());

        executeSql("DROP TRIGGER stop_history");
        store.save(next);
        assertSnapshotEquals(next, store.load().orElseThrow());
    }

    /**
     * 验证写入物品时即使数据库未报错，也不能提交缺少记录的存档.
     *
     * @throws SQLException 如果准备测试或读取存档失败
     */
    @Test
    void testSkippedItemPreventsSave() throws SQLException {
        SnapshotStore store = new SnapshotStore(getDatabase(), "new");
        GameSnapshot snapshot = visitLab();
        executeSql("CREATE TRIGGER skip_key BEFORE INSERT ON item_location "
                + "WHEN NEW.item_id = 'brass_key' "
                + "BEGIN SELECT RAISE(IGNORE); END");
        Assertions.assertThrows(SQLException.class,
                () -> store.save(snapshot));
        Assertions.assertTrue(store.load().isEmpty());
    }

    /**
     * 验证移动历史的序号存在空缺时拒绝读取.
     *
     * @throws SQLException 如果准备测试数据失败
     */
    @Test
    void testMissingHistoryEntry() throws SQLException {
        SnapshotStore store = new SnapshotStore(getDatabase(), "route");
        store.save(visitLab());
        executeSql("DELETE FROM room_history WHERE position = 1");
        Assertions.assertThrows(SQLException.class, store::load);
    }

    /**
     * 验证背包物品序号不连续时拒绝读取.
     *
     * @throws SQLException 如果准备测试数据失败
     */
    @Test
    void testInvalidInventoryOrder() throws SQLException {
        SnapshotStore store = new SnapshotStore(getDatabase(), "bag");
        store.save(visitLab());
        executeSql("UPDATE item_location SET position = 4 "
                + "WHERE item_id = 'brass_key'");
        Assertions.assertThrows(SQLException.class, store::load);
    }
}
