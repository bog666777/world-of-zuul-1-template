package cn.edu.whut.sept.zuul;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;

/**
 * 创建一局游戏的校园地图，为房间和初始物品分配固定标识.
 *
 * <p>不同游戏使用相同的标识，各自创建独立的房间和物品。
 * 标识不随房间描述、物品名称、放置位置或拾取顺序改变。
 * 通过标识查到的办公室、教材和实验报告也是本局胜利条件使用的对象。
 *
 * @author 彭鸿伟
 * @version 1.0.0
 */
final class Campus {

    /** 本局酒吧储物柜是否已被打开. */
    private boolean lockerOpen;

    /** 玩家出发的大学正门外. */
    private final Room outside;

    /** 按固定标识保存本局的全部房间，包括传送房间. */
    private final Map<String, Room> rooms;

    /** 按固定标识保存本局创建的物品，物品移动时仍可查到原对象. */
    private final Map<String, Item> items;

    /** 使用本局办公室、教材及实验报告设置的胜利条件. */
    private final WinCondition winCondition;

    /**
     * 设置校园出口、初始物品及胜利条件.
     *
     * <p>正门外分别通向讲堂、计算机实验室和酒吧。
     * 从实验室向东可进入计算机管理办公室，再向东进入传送房间。
     * 魔法饼干只会出现在讲堂、酒吧、实验室或办公室中。
     *
     * @param random 用于放置魔法饼干和选择传送目标的随机数生成器
     */
    Campus(final RandomGenerator random) {
        outside = new Room("outside the main entrance of the university",
                "Rain taps the gate. A bell rings in the theater to the east.");
        Room theater = new Room("in a lecture theater",
                "A half-finished proof fills the blackboard.");
        Room pub = new Room("in the campus pub",
                "A dart points to a brass locker. Try 'open locker'.");
        Room lab = new Room("in a computing lab",
                "Fans hum. Someone taped 'OFFICE' to the east door.");
        Room office = new Room("in the computing admin office",
                "The clerk inks a stamp. The east door glows blue.");

        // 办公室是传送入口所在的房间，不作为本次传送的目标。
        Room portal = new TeleportRoom("in a teleport room",
                List.of(outside, theater, pub, lab), random);
        rooms = Map.of("outside", outside, "theater", theater,
                "pub", pub, "lab", lab, "office", office, "portal", portal);

        // setExit 只设置单向出口，往返路径要在两个房间中分别设置。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);

        pub.setExit("east", outside);

        lab.setExit("north", outside);
        lab.setExit("east", office);

        office.setExit("west", lab);
        office.setExit("east", portal);

        // 地图初始化时只放置一次，玩家再次进入房间时保留原有物品。
        final Item map = new Item("map",
                "Frayed at the folds. Pick it up and type 'map'.", 20);
        final Item key = new Item("key", "A brass key stamped 'Pub'.", 35);
        final Item book = new Item("book",
                "Your student ID is scrawled inside the cover.", 650);
        final Item report = new Item("report",
                "Your lab results, minus one approval stamp.", 80);
        final Item cookie = Item.createMagicCookie();
        Map<String, Item> stock = new HashMap<>(Map.of(
                "campus_map", map, "brass_key", key,
                "textbook", book, "lab_report", report,
                "magic_cookie", cookie));

        outside.addItem(map);
        outside.addItem(key);
        theater.addItem(book);
        lab.addItem(report);

        CampusStock.populate(rooms, stock);
        items = Map.copyOf(stock);

        List<Room> candidates = List.of(theater, pub, lab, office);
        Room cookieRoom = candidates.get(random.nextInt(candidates.size()));
        cookieRoom.addItem(cookie);

        winCondition = new WinCondition(office, book, report);
    }

    /**
     * 获取玩家的起始房间.
     *
     * @return 本局游戏的大学正门外
     */
    Room getStartingRoom() {
        return outside;
    }

    /**
     * 获取与本局地图对应的胜利条件.
     *
     * @return 本局游戏的胜利条件
     */
    WinCondition getWinCondition() {
        return winCondition;
    }

    /**
     * 获取全部房间的固定标识.
     *
     * @return 包含传送房间在内的只读标识集合
     */
    Set<String> getRoomIds() {
        return rooms.keySet();
    }

    /**
     * 获取全部初始物品的固定标识.
     *
     * @return 只读标识集合，即使魔法饼干已被食用也保留其标识
     */
    Set<String> getItemIds() {
        return items.keySet();
    }

    /**
     * 按标识查找房间，查询传送房间时不会触发传送.
     *
     * @param id 房间的固定标识
     * @return 本局地图中对应的房间
     * @throws IllegalArgumentException 如果标识为空或未知
     */
    Room getRoom(final String id) {
        Room room = id == null ? null : rooms.get(id);
        if (room == null) {
            throw new IllegalArgumentException("Unknown room: " + id);
        }
        return room;
    }

    /**
     * 按标识查找物品，物品当前所在位置由房间和玩家分别记录.
     *
     * @param id 物品的固定标识
     * @return 本局地图初始化时创建的物品
     * @throws IllegalArgumentException 如果标识为空或未知
     */
    Item getItem(final String id) {
        Item item = id == null ? null : items.get(id);
        if (item == null) {
            throw new IllegalArgumentException("Unknown item: " + id);
        }
        return item;
    }

    /**
     * 获取本局房间的固定标识.
     *
     * @param room 需要识别的房间
     * @return 房间的固定标识
     * @throws IllegalArgumentException 如果房间不属于本局地图
     */
    String getRoomId(final Room room) {
        return findId(rooms, room);
    }

    /**
     * 获取本局物品的固定标识.
     *
     * @param item 需要识别的物品
     * @return 物品的固定标识
     * @throws IllegalArgumentException 如果物品不属于本局地图
     */
    String getItemId(final Item item) {
        return findId(items, item);
    }

    /**
     * 按对象引用匹配标识，防止相同的名称或描述造成误判.
     *
     * @param <T> 房间或物品类型
     * @param entries 本局标识与对象的对应关系
     * @param target 需要识别的对象
     * @return 与指定对象对应的固定标识
     * @throws IllegalArgumentException 如果找不到该对象
     */
    private static <T> String findId(final Map<String, T> entries,
                                     final T target) {
        for (Map.Entry<String, T> entry : entries.entrySet()) {
            if (entry.getValue() == target) {
                return entry.getKey();
            }
        }
        throw new IllegalArgumentException("Object is not on this campus.");
    }

    /**
     * 查询本局储物柜.
     *
     * @return 已打开时返回 true
     */
    boolean isLockerOpen() {
        return lockerOpen;
    }

    /**
     * 记录开柜结果，或恢复存档时的开关状态.
     *
     * @param unlocked 是否打开
     */
    void setLockerOpen(final boolean unlocked) {
        lockerOpen = unlocked;
    }
}
