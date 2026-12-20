package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link Player} 的移动历史、背包负重、物品转移及食用魔法饼干的效果.
 *
 * <p>各用例使用独立的房间和玩家，检查普通移动和传送后的回退顺序及背包状态。
 *
 * @author 彭鸿伟
 * @version 0.6.0-SNAPSHOT
 */
final class PlayerTest {

    /** 默认负重上限的预期值，单位为克. */
    private static final int DEFAULT_LIMIT = 700;

    /** 玩家食用一块魔法饼干后应达到的负重上限，单位为克. */
    private static final int INCREASED_LIMIT = 1000;

    /** 玩家最初所在的空房间. */
    private final Room room;

    /** 使用默认负重上限的测试玩家. */
    private final Player player;

    /** 当前用例使用的魔法饼干. */
    private final Item cookie = Item.createMagicCookie();

    /** 为当前用例创建空房间和从该房间出发的玩家. */
    PlayerTest() {
        room = new Room("in a study");
        player = new Player(" Alex ", room);
    }

    /** 验证姓名去除首尾空白，并检查初始位置、背包和默认负重上限. */
    @Test
    void testInitialState() {
        Assertions.assertEquals("Alex", player.getName());
        Assertions.assertSame(room, player.getCurrentRoom());
        Assertions.assertTrue(player.getItems().isEmpty());
        Assertions.assertEquals(0, player.getCarriedWeightInGrams());
        Assertions.assertEquals(DEFAULT_LIMIT, player.getMaxWeightInGrams());
    }

    /** 验证玩家姓名、起始房间及负重上限的参数约束. */
    @Test
    void testInvalidPlayerDetails() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Player("  ", room));
        Assertions.assertThrows(NullPointerException.class,
                () -> new Player("Alex", null));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Player("Alex", room, -1));
    }

    /** 验证即使没有反向出口，也能逐步回到起点，记录用尽后位置不变. */
    @Test
    void testBackThroughOneWayRooms() {
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        room.setExit("south", lab);
        lab.setExit("east", office);
        Assertions.assertSame(lab, player.tryMove("south"));
        Assertions.assertSame(office, player.tryMove("east"));

        Assertions.assertSame(lab, player.tryGoBack());
        Assertions.assertSame(lab, player.getCurrentRoom());
        Assertions.assertSame(room, player.tryGoBack());
        Assertions.assertNull(player.tryGoBack());
        Assertions.assertSame(room, player.getCurrentRoom());
    }

    /** 验证移动失败时既不增加记录，也不丢失已有记录. */
    @Test
    void testFailedMoveKeepsHistory() {
        Room lab = new Room("in a lab");
        room.setExit("south", lab);
        Assertions.assertSame(lab, player.tryMove("south"));

        Assertions.assertNull(player.tryMove("east"));
        Assertions.assertSame(lab, player.getCurrentRoom());
        Assertions.assertSame(room, player.tryGoBack());
        Assertions.assertNull(player.tryGoBack());
    }

    /** 验证沿出口再次经过起点时，移动历史中保留每次经过该房间的记录. */
    @Test
    void testBackThroughRepeatedRoom() {
        Room lab = new Room("in a lab");
        room.setExit("south", lab);
        lab.setExit("north", room);
        Assertions.assertSame(lab, player.tryMove("south"));
        Assertions.assertSame(room, player.tryMove("north"));
        Assertions.assertSame(lab, player.tryMove("south"));

        Assertions.assertSame(room, player.tryGoBack());
        Assertions.assertSame(lab, player.tryGoBack());
        Assertions.assertSame(room, player.tryGoBack());
        Assertions.assertNull(player.tryGoBack());
    }

    /** 验证回退后改走其他出口时，后续回退只经过新路线及之前的共同路段. */
    @Test
    void testNewRouteAfterBack() {
        Room hall = new Room("in a hall");
        Room lab = new Room("in a lab");
        Room office = new Room("in an office");
        room.setExit("south", hall);
        hall.setExit("east", lab);
        hall.setExit("west", office);
        Assertions.assertSame(hall, player.tryMove("south"));
        Assertions.assertSame(lab, player.tryMove("east"));
        Assertions.assertSame(hall, player.tryGoBack());

        Assertions.assertSame(office, player.tryMove("west"));
        Assertions.assertSame(hall, player.tryGoBack());
        Assertions.assertSame(room, player.tryGoBack());
        Assertions.assertNull(player.tryGoBack());
    }

    /** 验证共用同一组房间的两名玩家各自保存移动历史. */
    @Test
    void testIndependentPlayerHistories() {
        Room lab = new Room("in a lab");
        room.setExit("south", lab);
        lab.setExit("north", room);
        Player other = new Player("Sam", lab);
        Assertions.assertSame(lab, player.tryMove("south"));
        Assertions.assertNull(other.tryGoBack());
        Assertions.assertSame(room, other.tryMove("north"));

        Assertions.assertSame(room, player.tryGoBack());
        Assertions.assertSame(lab, other.tryGoBack());
        Assertions.assertNull(player.tryGoBack());
        Assertions.assertNull(other.tryGoBack());
    }

    /** 验证传送回起点后仍可逐步回退，传送房间本身不占用历史记录. */
    @Test
    void testTeleportSkipsPortalInHistory() {
        Room office = new Room("in an office");
        room.setExit("south", office);
        office.setExit("east", new TeleportRoom("in a portal",
                List.of(room), new Random(0)));

        Assertions.assertSame(office, player.tryMove("south"));
        Assertions.assertSame(room, player.tryMove("east"));
        Assertions.assertSame(room, player.getCurrentRoom());
        Assertions.assertSame(office, player.tryGoBack());
        Assertions.assertSame(office, player.getCurrentRoom());
        Assertions.assertSame(room, player.tryGoBack());
        Assertions.assertNull(player.tryGoBack());
    }

    /** 验证传送和回退均保留背包物品、物品总重量及食用饼干后的负重上限. */
    @Test
    void testTeleportKeepsInventoryAndLimit() {
        Room lab = new Room("in a lab");
        room.setExit("east", new TeleportRoom("in a portal",
                List.of(lab), new Random(0)));
        final Item key = new Item("key", "A brass key.", 35);
        room.addItem(key);
        room.addItem(cookie);
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                player.takeItem("key"));
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                player.takeItem("cookie"));
        Assertions.assertEquals(Player.EatResult.EATEN, player.eatCookie());

        Assertions.assertSame(lab, player.tryMove("east"));
        assertKeyAndIncreasedLimit(key);
        Assertions.assertSame(room, player.tryGoBack());
        assertKeyAndIncreasedLimit(key);
    }

    /**
     * 核对玩家只携带原来的钥匙，且仍享有魔法饼干带来的负重提升.
     *
     * @param key 传送前拾取的钥匙
     */
    private void assertKeyAndIncreasedLimit(final Item key) {
        Assertions.assertEquals(List.of(key), player.getItems());
        Assertions.assertEquals(key.getWeightInGrams(),
                player.getCarriedWeightInGrams());
        Assertions.assertEquals(INCREASED_LIMIT,
                player.getMaxWeightInGrams());
    }

    /** 验证总重量恰好达到上限时允许拾取，满载后仍能携带零重量物品. */
    @Test
    void testExactLimitAndWeightlessItem() {
        final Item book = new Item("book", "A textbook.", 650);
        final Item pen = new Item("pen", "A metal pen.", 50);
        final Item note = new Item("note", "A note.", 0);
        for (Item item : List.of(book, pen, note)) {
            room.addItem(item);
            Assertions.assertEquals(Player.TakeResult.TAKEN,
                    player.takeItem(item.getName()));
        }

        Assertions.assertTrue(room.getItems().isEmpty());
        Assertions.assertEquals(List.of(book, pen, note), player.getItems());
        Assertions.assertEquals(DEFAULT_LIMIT,
                player.getCarriedWeightInGrams());
    }

    /** 验证超重一克时拒绝拾取，保留背包及房间中物品的原有顺序. */
    @Test
    void testOverweightKeepsBothLists() {
        final Item bag = new Item("bag", "A bag.", 650);
        final Item box = new Item("box", "A small box.", 51);
        final Item key = new Item("key", "A key.", 10);
        room.addItem(bag);
        room.addItem(box);
        room.addItem(key);
        player.takeItem("bag");

        Assertions.assertEquals(Player.TakeResult.TOO_HEAVY,
                player.takeItem("box"));
        Assertions.assertEquals(List.of(bag), player.getItems());
        Assertions.assertEquals(List.of(box, key), room.getItems());
        Assertions.assertEquals(bag.getWeightInGrams(),
                player.getCarriedWeightInGrams());
        Assertions.assertEquals(
                box.getWeightInGrams() + key.getWeightInGrams(),
                room.getTotalItemWeightInGrams());
    }

    /** 验证拾取及丢弃同名物品时，优先转移最早放入的那一件. */
    @Test
    void testSameNameTransferOrder() {
        final Item first = new Item("key", "A brass key.", 10);
        final Item second = new Item("key", "A steel key.", 20);
        room.addItem(first);
        room.addItem(second);

        player.takeItem("key");
        Assertions.assertEquals(List.of(first), player.getItems());
        Assertions.assertEquals(List.of(second), room.getItems());
        player.takeItem("key");
        Assertions.assertTrue(player.dropItem("key"));
        Assertions.assertEquals(List.of(second), player.getItems());
        Assertions.assertEquals(List.of(first), room.getItems());
    }

    /** 验证玩家移动后能将背包中的全部物品按拾取顺序放入新房间. */
    @Test
    void testDropAllAfterMoving() {
        Room lab = new Room("in a lab");
        room.setExit("east", lab);
        final Item map = new Item("map", "A map.", 20);
        final Item key = new Item("key", "A key.", 35);
        final Item book = new Item("book", "A book.", 650);
        room.addItem(map);
        room.addItem(key);
        lab.addItem(book);
        player.takeItem("key");
        player.takeItem("map");

        Assertions.assertSame(lab, player.tryMove("east"));
        Assertions.assertEquals(2, player.dropAllItems());
        Assertions.assertEquals(List.of(book, key, map), lab.getItems());
        Assertions.assertTrue(room.getItems().isEmpty());
        Assertions.assertTrue(player.getItems().isEmpty());
        Assertions.assertEquals(0, player.getCarriedWeightInGrams());
        Assertions.assertEquals(0, player.dropAllItems());
    }

    /** 验证背包查询结果只读，且后续操作不会改变先前的快照. */
    @Test
    void testReadOnlyInventorySnapshot() {
        final Item map = new Item("map", "A map.", 20);
        room.addItem(map);
        player.takeItem("map");
        List<Item> snapshot = player.getItems();

        Assertions.assertThrows(UnsupportedOperationException.class,
                snapshot::clear);
        player.dropItem("map");
        Assertions.assertEquals(List.of(map), snapshot);
        Assertions.assertTrue(player.getItems().isEmpty());
    }

    /** 验证满载时食用饼干能减轻当前负重，并使原本超重的物品可以拾取. */
    @Test
    void testEatingIncreasesCapacity() {
        final Item book = new Item("book", "A textbook.", 650);
        final Item report = new Item("report", "A report.", 80);
        room.addItem(book);
        room.addItem(cookie);
        room.addItem(report);
        player.takeItem("book");
        player.takeItem("cookie");
        Assertions.assertEquals(player.getMaxWeightInGrams(),
                player.getCarriedWeightInGrams());
        Assertions.assertEquals(Player.TakeResult.TOO_HEAVY,
                player.takeItem("report"));

        Assertions.assertEquals(Player.EatResult.EATEN, player.eatCookie());
        Assertions.assertEquals(INCREASED_LIMIT,
                player.getMaxWeightInGrams());
        Assertions.assertEquals(book.getWeightInGrams(),
                player.getCarriedWeightInGrams());
        Assertions.assertEquals(List.of(book), player.getItems());
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                player.takeItem("report"));
        Assertions.assertEquals(
                book.getWeightInGrams() + report.getWeightInGrams(),
                player.getCarriedWeightInGrams());
    }

    /** 验证同名普通物品没有魔法效果，食用时只移除真正的魔法饼干. */
    @Test
    void testOrdinaryItemNamedCookie() {
        final Item toy = new Item("cookie", "A wooden toy.", 10);
        int limit = player.getMaxWeightInGrams();
        room.addItem(toy);
        room.addItem(cookie);
        player.takeItem("cookie");
        Assertions.assertEquals(Player.EatResult.NOT_CARRIED,
                player.eatCookie());
        Assertions.assertEquals(limit, player.getMaxWeightInGrams());

        player.takeItem("cookie");
        Assertions.assertEquals(Player.EatResult.EATEN, player.eatCookie());
        Assertions.assertEquals(List.of(toy), player.getItems());
        Assertions.assertEquals(toy.getWeightInGrams(),
                player.getCarriedWeightInGrams());
    }

    /** 验证丢弃后需重新拾取才能食用，同一块饼干只生效一次. */
    @Test
    void testDropAndEatOnce() {
        room.addItem(cookie);
        player.takeItem("cookie");
        Assertions.assertTrue(player.dropItem("cookie"));
        Assertions.assertEquals(Player.EatResult.NOT_CARRIED,
                player.eatCookie());
        Assertions.assertEquals(List.of(cookie), room.getItems());

        player.takeItem("cookie");
        Assertions.assertEquals(Player.EatResult.EATEN, player.eatCookie());
        Assertions.assertEquals(Player.EatResult.NOT_CARRIED,
                player.eatCookie());
        Assertions.assertEquals(INCREASED_LIMIT,
                player.getMaxWeightInGrams());
        Assertions.assertTrue(player.getItems().isEmpty());
    }

    /** 验证提高上限会导致整数溢出时保留饼干及原负重上限. */
    @Test
    void testLimitOverflowKeepsCookie() {
        Player carrier = new Player("Sam", room, Integer.MAX_VALUE);
        room.addItem(cookie);
        carrier.takeItem("cookie");

        Assertions.assertEquals(Player.EatResult.LIMIT_REACHED,
                carrier.eatCookie());
        Assertions.assertEquals(Integer.MAX_VALUE,
                carrier.getMaxWeightInGrams());
        Assertions.assertEquals(List.of(cookie), carrier.getItems());
    }
}
