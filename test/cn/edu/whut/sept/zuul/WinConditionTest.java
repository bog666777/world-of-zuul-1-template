package cn.edu.whut.sept.zuul;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link WinCondition} 对提交地点及随身任务物品的判定.
 *
 * <p>将每件测试物品的重量设为 1 克，单独验证提交地点、任务物品及背包状态。
 * 校园地图中实际物品的重量限制由 {@link GameTest} 验证。
 *
 * @author 彭鸿伟
 * @version 0.7.0-SNAPSHOT
 */
final class WinConditionTest {

    /** 本次任务指定的提交地点. */
    private final Room office = new Room("in an office");

    /** 本次任务指定的教材. */
    private final Item book = new Item("book", "A textbook.", 1);

    /** 本次任务指定的实验报告. */
    private final Item report = new Item("report", "A lab report.", 1);

    /** 只接受指定房间和两件指定物品的胜利条件. */
    private final WinCondition condition =
            new WinCondition(office, book, report);

    /** 初始位于办公室且背包为空的玩家. */
    private final Player player = new Player("Alex", office);

    /** 将两件任务物品放在办公室内，便于分别拾取和丢弃. */
    WinConditionTest() {
        office.addItem(book);
        office.addItem(report);
    }

    /** 验证设置胜利条件时必须提供提交地点和两件不同的物品. */
    @Test
    void testInvalidConfiguration() {
        Assertions.assertThrows(NullPointerException.class,
                () -> new WinCondition(null, book, report));
        Assertions.assertThrows(NullPointerException.class,
                () -> new WinCondition(office, null, report));
        Assertions.assertThrows(NullPointerException.class,
                () -> new WinCondition(office, book, null));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new WinCondition(office, book, book));
    }

    /** 验证优先检查提交地点，物品齐全时也不能在描述相同的其他房间提交. */
    @Test
    void testOfficeIdentity() {
        Room other = new Room(office.getShortDescription());
        office.setExit("east", other);
        Assertions.assertSame(other, player.tryMove("east"));
        Assertions.assertEquals(WinCondition.Result.WRONG_ROOM,
                condition.check(player));
        Assertions.assertSame(office, player.tryGoBack());

        player.takeItem("book");
        player.takeItem("report");
        Assertions.assertEquals(WinCondition.Result.READY,
                condition.check(player));

        Assertions.assertSame(other, player.tryMove("east"));
        Assertions.assertEquals(WinCondition.Result.WRONG_ROOM,
                condition.check(player));
        Assertions.assertSame(office, player.tryGoBack());
        Assertions.assertEquals(WinCondition.Result.READY,
                condition.check(player));
    }

    /** 验证同名物品不能替代任务物品，也不会遮挡稍后拾取的真正任务物品. */
    @Test
    void testItemIdentity() {
        Room hall = new Room("in a hall");
        hall.addItem(new Item("book", "A textbook.", 1));
        hall.addItem(new Item("report", "A lab report.", 1));
        office.setExit("west", hall);
        Assertions.assertSame(hall, player.tryMove("west"));
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                player.takeItem("book"));
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                player.takeItem("report"));
        Assertions.assertSame(office, player.tryGoBack());

        Assertions.assertEquals(WinCondition.Result.MISSING_BOTH,
                condition.check(player));
        player.takeItem("report");
        Assertions.assertEquals(WinCondition.Result.MISSING_BOOK,
                condition.check(player));
        player.takeItem("book");
        Assertions.assertEquals(WinCondition.Result.READY,
                condition.check(player));
    }

    /** 验证只计算随身物品，每次拾取、丢弃和拾回后均按当前背包判定. */
    @Test
    void testDropAndRetake() {
        Assertions.assertEquals(WinCondition.Result.MISSING_BOTH,
                condition.check(player));
        player.takeItem("book");
        Assertions.assertEquals(WinCondition.Result.MISSING_REPORT,
                condition.check(player));
        player.takeItem("report");
        Assertions.assertEquals(WinCondition.Result.READY,
                condition.check(player));

        Assertions.assertTrue(player.dropItem("book"));
        Assertions.assertEquals(WinCondition.Result.MISSING_BOOK,
                condition.check(player));
        player.takeItem("book");
        Assertions.assertEquals(WinCondition.Result.READY,
                condition.check(player));
    }

    /** 验证同处一室的两名玩家不能共用彼此背包中的任务物品. */
    @Test
    void testSeparateBackpacks() {
        Player other = new Player("Blair", office);
        player.takeItem("book");
        other.takeItem("report");
        Assertions.assertEquals(WinCondition.Result.MISSING_REPORT,
                condition.check(player));
        Assertions.assertEquals(WinCondition.Result.MISSING_BOOK,
                condition.check(other));
    }

    /** 验证重复检查不会消耗物品，也不会改变位置、负重及物品顺序. */
    @Test
    void testRepeatedChecksPreserveState() {
        Item key = new Item("key", "A spare key.", 1);
        Item map = new Item("map", "A map.", 1);
        office.addItem(key);
        office.addItem(map);
        player.takeItem("report");
        player.takeItem("key");
        player.takeItem("book");
        int weight = player.getCarriedWeightInGrams();
        int limit = player.getMaxWeightInGrams();

        Assertions.assertEquals(WinCondition.Result.READY,
                condition.check(player));
        Assertions.assertEquals(WinCondition.Result.READY,
                condition.check(player));
        Assertions.assertSame(office, player.getCurrentRoom());
        Assertions.assertEquals(List.of(report, key, book), player.getItems());
        Assertions.assertEquals(List.of(map), office.getItems());
        Assertions.assertEquals(weight, player.getCarriedWeightInGrams());
        Assertions.assertEquals(limit, player.getMaxWeightInGrams());
    }
}
