package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link GameSnapshot} 的只读副本、固定标识和恢复前的状态检查.
 *
 * <p>快照只保存标识，恢复后使用目标地图中的对象。
 * 检查无效快照时，目标玩家已有移动历史和背包物品。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
final class GameSnapshotTest {

    /** 作为快照恢复目标的校园地图. */
    private final Campus campus;

    /** 当前游戏的玩家. */
    private final Player player;

    /** 新游戏的房间清单及初始物品分布. */
    private final Map<String, List<String>> rooms;

    /** 为每个用例建立独立的校园地图并记录初始物品分布. */
    GameSnapshotTest() {
        campus = new Campus(new Random(0));
        player = new Player("Alex", campus.getStartingRoom());
        rooms = GameSnapshot.capture(campus, player).getRoomItems();
    }

    /** 验证构造时复制传入的集合，查询时也不能修改房间内的物品列表. */
    @Test
    void testReadOnlyCopies() {
        List<String> history = new ArrayList<>(List.of("outside"));
        List<String> carried = new ArrayList<>(List.of("brass_key"));
        List<String> outside = new ArrayList<>(List.of("campus_map"));
        Map<String, List<String>> contents = new HashMap<>(rooms);
        contents.put("outside", outside);
        GameSnapshot snapshot = new GameSnapshot("Alex", "lab",
                Player.DEFAULT_MAX_WEIGHT, history, carried, contents);

        history.clear();
        carried.clear();
        outside.clear();
        contents.clear();
        Assertions.assertEquals(List.of("outside"), snapshot.getRoomHistory());
        Assertions.assertEquals(List.of("brass_key"), snapshot.getInventory());
        List<String> items = snapshot.getRoomItems().get("outside");
        Assertions.assertEquals(List.of("campus_map"), items);
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> items.add("brass_key"));
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> snapshot.getInventory().clear());
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> snapshot.getRoomHistory().clear());
        Assertions.assertThrows(UnsupportedOperationException.class,
                () -> snapshot.getRoomItems().clear());
    }

    /** 验证跨局恢复使用本局对象，保存后的移动和丢弃不会改变快照. */
    @Test
    void testRestoreOnAnotherCampus() {
        player.takeItem("key");
        player.tryMove("south");
        player.takeItem("report");
        GameSnapshot saved = GameSnapshot.capture(campus, player);
        player.dropAllItems();
        player.tryGoBack();

        Campus next = new Campus(new Random(1));
        Player other = new Player("Blair", next.getStartingRoom());
        saved.restore(next, other);
        Assertions.assertEquals("Alex", other.getName());
        Assertions.assertSame(next.getRoom("lab"), other.getCurrentRoom());
        Assertions.assertSame(next.getItem("brass_key"),
                other.getItems().get(0));
        Assertions.assertSame(next.getItem("lab_report"),
                other.getItems().get(1));
        Assertions.assertNull(other.getCurrentRoom().findItem("report"));
        Assertions.assertSame(next.getStartingRoom(), other.tryGoBack());
        Assertions.assertNull(other.getCurrentRoom().findItem("key"));
        Assertions.assertNull(other.tryGoBack());
    }

    /** 验证同名物品和描述相同的外部房间不能冒用本局标识. */
    @Test
    void testUnregisteredObjects() {
        Campus other = new Campus(new Random(0));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> campus.getRoomId(other.getStartingRoom()));
        campus.getStartingRoom().addItem(other.getItem("brass_key"));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> GameSnapshot.capture(campus, player));
    }

    /**
     * 尝试恢复无效快照，检查原有玩家和房间均未被改写.
     *
     * @param invalid 含有非法状态的快照
     */
    private void assertRejected(final GameSnapshot invalid) {
        Campus target = new Campus(new Random(0));
        Player current = new Player("Alex", target.getStartingRoom());
        current.takeItem("key");
        current.tryMove("south");
        GameSnapshot before = GameSnapshot.capture(target, current);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> invalid.restore(target, current));
        Assertions.assertEquals("Alex", current.getName());
        Assertions.assertSame(target.getRoom("lab"), current.getCurrentRoom());
        Assertions.assertEquals(Player.DEFAULT_MAX_WEIGHT,
                current.getMaxWeightInGrams());
        Assertions.assertEquals(List.of(target.getStartingRoom()),
                current.getRoomHistory());
        Assertions.assertEquals(List.of(target.getItem("brass_key")),
                current.getItems());
        Assertions.assertEquals(before.getRoomItems(),
                GameSnapshot.capture(target, current).getRoomItems());
    }

    /** 验证不能跨过实验室直达办公室，也不能把传送入口作为落脚点. */
    @Test
    void testImpossibleRoutes() {
        int limit = Player.DEFAULT_MAX_WEIGHT;
        assertRejected(new GameSnapshot("Blair", "office", limit,
                List.of("outside"), List.of(), rooms));
        assertRejected(new GameSnapshot("Blair", "portal", limit,
                List.of("office", "lab", "outside"), List.of(), rooms));
        assertRejected(new GameSnapshot("Blair", "lab", limit,
                List.of(), List.of(), rooms));
    }

    /**
     * 检查位于起点且负重上限正常的快照，只改变物品归属.
     *
     * @param contents 房间中的物品分布
     * @param carried 放入背包的物品标识
     */
    private void rejectItems(final Map<String, List<String>> contents,
                             final String... carried) {
        assertRejected(new GameSnapshot("Blair", "outside",
                Player.DEFAULT_MAX_WEIGHT, List.of(), List.of(carried),
                contents));
    }

    /** 验证缺少空房间、物品重复、物品丢失或放在传送入口时均不能恢复. */
    @Test
    void testInvalidRoomContents() {
        Map<String, List<String>> contents = new HashMap<>(rooms);
        contents.remove("portal");
        rejectItems(contents);
        rejectItems(rooms, "brass_key");

        contents.put("portal", List.of());
        contents.put("outside", List.of("campus_map"));
        rejectItems(contents);
        contents.put("portal", List.of("brass_key"));
        rejectItems(contents);
    }

    /** 验证饼干未食用时不能提高负重上限，也不能同时携带超重的任务物品. */
    @Test
    void testInvalidWeight() {
        int limit = Player.DEFAULT_MAX_WEIGHT;
        assertRejected(new GameSnapshot("Blair", "outside",
                limit + Player.COOKIE_BONUS, List.of(), List.of(), rooms));

        Map<String, List<String>> contents = new HashMap<>(rooms);
        contents.replaceAll((id, items) -> items.stream()
                .filter(item -> !item.equals("textbook")
                        && !item.equals("lab_report")).toList());
        rejectItems(contents, "textbook", "lab_report");
    }
}
