package cn.edu.whut.sept.zuul;

import java.sql.SQLException;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证批量操作、校园路线、储物柜及跨局读档.
 *
 * @author 彭鸿伟
 * @version 1.1.0-SNAPSHOT
 */
final class ExplorationTest extends DatabaseTestSupport {

    /** 创建测试实例. */
    ExplorationTest() {
    }

    /** 同种物品分批取放，房间和背包各自计算件数及重量. */
    @Test
    void testSplitStack() {
        String log = session("go east", "look", "take chalk 2", "items",
                "drop chalk", "items");
        Assertions.assertTrue(log.contains("chalk x3 (5 g each, 15 g total)"));
        Assertions.assertTrue(log.contains("Backpack total: 10 g"));
        Assertions.assertTrue(log.contains("Backpack total: 5 g"));
        Assertions.assertTrue(log.contains("chalk x2 (5 g each, 10 g total)"));
    }

    /** 数量越界、格式错误、多余参数和库存不足不改变库存. */
    @Test
    void testBadCount() {
        for (String count : List.of("0", "-1", "1.5", "1 x", "4",
                "2147483648", "2147483647")) {
            String log = session("go east", "take chalk " + count,
                    "take chalk", "drop chalk " + count, "drop all 2",
                    "items");
            Assertions.assertTrue(log.contains("Backpack total: 5 g"), count);
        }
    }

    /** 不能只装入可容纳的那一部分物品. */
    @Test
    void testAtomicTransfer() {
        Room room = new Room("store");
        Item first = new Item("coin", "silver", 1);
        Item other = new Item("coin", "gold", 2);
        room.addItem(first);
        room.addItem(other);
        Player player = new Player("Li", room, 2);
        Assertions.assertEquals(Player.TakeResult.TOO_HEAVY,
                player.takeItems("coin", 2));
        Assertions.assertEquals(List.of(first, other), room.getItems());
        Assertions.assertTrue(player.getItems().isEmpty());
    }

    /** 地图只在背包内有效，移动及回退后指示实际位置. */
    @Test
    void testMap() {
        String log = session("map", "take map", "map now", "go south",
                "map", "back", "map", "drop map", "map");
        Assertions.assertTrue(log.contains("Type 'map' without"));
        Assertions.assertTrue(log.contains("You are here: lab"));
        Assertions.assertTrue(log.contains("You are here: outside"));
        Assertions.assertEquals(2, log.lines()
                .filter(line -> line.contains("Carry the map first")).count());
    }

    /** 无钥匙、位置错误及多余参数都不能开柜. */
    @Test
    void testLocked() {
        String log = session("open locker", "go west", "open locker",
                "back", "take key", "go west", "open locker now");
        Assertions.assertTrue(log.contains("locker is in the campus pub"));
        Assertions.assertTrue(log.contains("Find the brass key"));
        Assertions.assertTrue(log.contains("Type 'open locker'"));
        Assertions.assertFalse(log.contains("compass reads"));
    }

    /**
     * 验证开柜、放下钥匙、分批取物并重启后的完整状态.
     *
     * @throws SQLException 如果临时存档无法读取
     */
    @Test
    void testLockerAndItems() throws SQLException {
        session("take key", "go west", "open locker", "drop key", "back",
                "go east", "take chalk 3", "drop chalk 2", "save trip");
        GameSnapshot saved = new SnapshotStore(getDatabase(), "trip")
                .load().orElseThrow();
        Assertions.assertTrue(saved.isLockerOpen());
        Assertions.assertEquals(List.of("chalk_3"), saved.getInventory());
        String log = session("load trip", "back", "go west", "open locker");
        Assertions.assertTrue(log.contains("compass reads"));
        Assertions.assertFalse(log.contains("The key turns"));
    }

    /** 线索跟随饼干移动，吃掉后不再指向旧房间. */
    @Test
    void testLiveClue() {
        String log = session("take key", "go west", "open locker", "back",
                "go south", "take cookie", "back", "go west", "open locker",
                "drop cookie", "open locker", "take cookie", "eat cookie",
                "open locker");
        for (String clue : List.of("in a computing lab", "in your backpack",
                "in the campus pub", "has been eaten")) {
            Assertions.assertTrue(log.contains("The cookie "
                    + (clue.startsWith("has") ? "" : "is ") + clue), clue);
        }
    }

    /** 每次建图均保留稳定标识并使用独立物品对象. */
    @Test
    void testDistinctItems() {
        Campus first = new Campus(new Random(1));
        Campus second = new Campus(new Random(2));
        Assertions.assertEquals(first.getItemIds(), second.getItemIds());
        Assertions.assertNotSame(first.getItem("pen_1"),
                second.getItem("pen_1"));
        Assertions.assertNotSame(first.getItem("pen_1"),
                first.getItem("pen_2"));
    }
}
