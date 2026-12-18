package cn.edu.whut.sept.zuul;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link Item} 的属性以及 {@link Room} 对物品的存储、查询及重量统计.
 *
 * @author 彭鸿伟
 * @version 0.4.0-SNAPSHOT
 */
final class RoomItemsTest {

    /** 当前用例独享的空房间. */
    private final Room room;

    /** 为每个用例创建一个独立的房间，避免物品在用例间共享. */
    RoomItemsTest() {
        room = new Room("in a lab");
    }

    /** 验证物品保留有效名称、描述和以克为单位的重量. */
    @Test
    void testItemDetails() {
        Item note = new Item(" note ", " A note. ", 1);

        Assertions.assertEquals("note", note.getName());
        Assertions.assertEquals("A note.", note.getDescription());
        Assertions.assertEquals(1, note.getWeightInGrams());
    }

    /** 验证物品不能使用空白名称、空白描述或负重量. */
    @Test
    void testInvalidItemDetails() {
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Item(" ", "A note.", 1));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Item("note", " ", 1));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new Item("note", "A note.", -1));
    }

    /** 验证在一个房间内放入物品不会影响另一个房间. */
    @Test
    void testIndependentRooms() {
        Room office = new Room("in an office");
        Item key = new Item("key", "A small key.", 2);

        room.addItem(key);

        Assertions.assertEquals(List.of(key), room.getItems());
        Assertions.assertTrue(office.getItems().isEmpty());
    }

    /** 验证同名物品均被保留，查询顺序与放入顺序一致. */
    @Test
    void testItemsWithSameName() {
        Item first = new Item("pen", "A red pen.", 1);
        Item second = new Item("pen", "A blue pen.", 2);

        room.addItem(first);
        room.addItem(second);

        Assertions.assertEquals(List.of(first, second), room.getItems());
    }

    /** 验证调用方无法修改查询结果，后续添加物品也不改变旧结果. */
    @Test
    void testReadOnlySnapshot() {
        Item note = new Item("note", "A note.", 1);
        Item pen = new Item("pen", "A pen.", 2);
        room.addItem(note);
        List<Item> snapshot = room.getItems();

        Assertions.assertThrows(
                UnsupportedOperationException.class, snapshot::clear);
        room.addItem(pen);

        Assertions.assertEquals(List.of(note), snapshot);
        Assertions.assertEquals(List.of(note, pen), room.getItems());
    }

    /** 验证放入空引用时房间内的物品列表保持不变. */
    @Test
    void testNullItem() {
        Assertions.assertThrows(NullPointerException.class,
                () -> room.addItem(null));
        Assertions.assertTrue(room.getItems().isEmpty());
    }

    /** 验证房间总重量超出整数范围时能正确统计，玩家也不能超重拾取. */
    @Test
    void testLargeWeightsDoNotOverflow() {
        Player carrier = new Player("Sam", room, Integer.MAX_VALUE);
        final Item crate = new Item(
                "crate", "A crate.", Integer.MAX_VALUE);
        final Item pin = new Item("pin", "A pin.", 1);
        room.addItem(crate);
        room.addItem(pin);

        Assertions.assertEquals((long) Integer.MAX_VALUE + 1,
                room.getTotalItemWeightInGrams());
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                carrier.takeItem("crate"));
        Assertions.assertEquals(Player.TakeResult.TOO_HEAVY,
                carrier.takeItem("pin"));
        Assertions.assertEquals(List.of(pin), room.getItems());
        Assertions.assertEquals(Integer.MAX_VALUE,
                carrier.getCarriedWeightInGrams());
    }
}
