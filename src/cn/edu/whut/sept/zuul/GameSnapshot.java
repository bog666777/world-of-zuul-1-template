package cn.edu.whut.sept.zuul;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 保存一局游戏在某一时刻的玩家状态和物品分布.
 *
 * <p>快照只记录固定标识和值，所有集合均为只读副本。
 * 恢复时使用目标游戏的房间和物品，保证出口和胜利条件仍指向同一批对象。
 * 已食用的魔法饼干不会出现在任何物品列表中，负重上限应与此一致。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
final class GameSnapshot {
    /** 酒吧储物柜是否已解锁. */
    private final boolean lockerOpen;

    /** 玩家姓名. */
    private final String playerName;

    /** 玩家实际所在的房间标识. */
    private final String currentRoomId;

    /** 当前负重上限，单位为克. */
    private final int maxWeightInGrams;

    /** 按回退顺序保存的房间标识，允许重复. */
    private final List<String> roomHistory;

    /** 按拾取顺序保存的背包物品标识. */
    private final List<String> inventory;

    /** 从房间标识到该房间物品标识列表的映射，包含空房间. */
    private final Map<String, List<String>> roomItems;

    /**
     * 复制快照数据，房间和物品标识在恢复前与本局地图核对.
     *
     * @param name 玩家姓名
     * @param location 当前房间标识
     * @param limitInGrams 负重上限，单位为克
     * @param history 下一次回退的房间排在最前的历史记录
     * @param carried 按拾取顺序排列的背包物品标识
     * @param contents 按放入顺序排列的各房间物品标识
     * @throws NullPointerException 如果参数、集合元素或映射的键或值为空引用
     * @throws IllegalArgumentException 如果姓名为空白或负重上限为负数
     */
    GameSnapshot(final String name, final String location,
                 final int limitInGrams, final List<String> history,
                 final List<String> carried,
                 final Map<String, List<String>> contents) {
        this(name, location, limitInGrams, history, carried, contents, false);
    }

    /**
     * 同时保存背包、房间物品和储物柜开关.
     *
     * @param name 玩家姓名
     * @param location 当前位置
     * @param limitInGrams 负重上限
     * @param history 移动历史
     * @param carried 背包物品
     * @param contents 房间物品
     * @param unlocked 储物柜是否已经打开
     */
    GameSnapshot(final String name, final String location,
                 final int limitInGrams, final List<String> history,
                 final List<String> carried,
                 final Map<String, List<String>> contents,
                 final boolean unlocked) {
        lockerOpen = unlocked;
        playerName = Objects.requireNonNull(name, "name").strip();
        currentRoomId = Objects.requireNonNull(location, "location");
        if (playerName.isEmpty() || limitInGrams < 0) {
            throw new IllegalArgumentException("Invalid player data.");
        }
        maxWeightInGrams = limitInGrams;
        roomHistory = List.copyOf(history);
        inventory = List.copyOf(carried);

        // 每个房间的列表也需要复制，避免后续操作改变快照。
        Map<String, List<String>> copy = new HashMap<>();
        contents.forEach((id, items) -> copy.put(id, List.copyOf(items)));
        roomItems = Map.copyOf(copy);
    }

    /**
     * 使用校园地图的固定标识记录游戏进度.
     *
     * @param campus 当前游戏的校园地图
     * @param player 当前玩家
     * @return 不持有房间或物品引用的快照
     * @throws IllegalArgumentException 如果玩家状态或物品分布与地图不符
     */
    static GameSnapshot capture(final Campus campus, final Player player) {
        Map<String, List<String>> contents = new HashMap<>();
        for (String id : campus.getRoomIds()) {
            contents.put(id, campus.getRoom(id).getItems().stream()
                    .map(campus::getItemId).toList());
        }
        GameSnapshot snapshot = new GameSnapshot(player.getName(),
                campus.getRoomId(player.getCurrentRoom()),
                player.getMaxWeightInGrams(),
                player.getRoomHistory().stream()
                        .map(campus::getRoomId).toList(),
                player.getItems().stream().map(campus::getItemId).toList(),
                contents, campus.isLockerOpen());
        snapshot.validate(campus);
        return snapshot;
    }

    /**
     * 恢复玩家及各房间的物品，保留目标游戏中的对象及其连接关系.
     *
     * <p>先校验并解析全部标识。玩家状态通过负重检查后，
     * 再用已解析的列表替换各房间物品，避免无效快照覆盖当前进度。
     *
     * @param campus 需要恢复进度的校园地图
     * @param player 需要恢复状态的玩家
     * @throws IllegalArgumentException 如果快照与地图或游戏规则不符
     */
    void restore(final Campus campus, final Player player) {
        validate(campus);
        Room location = campus.getRoom(currentRoomId);
        List<Room> history = roomHistory.stream().map(campus::getRoom).toList();
        List<Item> carried = inventory.stream().map(campus::getItem).toList();
        Map<Room, List<Item>> contents = new HashMap<>();
        roomItems.forEach((id, items) -> contents.put(campus.getRoom(id),
                items.stream().map(campus::getItem).toList()));

        player.restoreState(playerName, location, maxWeightInGrams,
                history, carried);
        contents.forEach(Room::replaceItems);
        campus.setLockerOpen(lockerOpen);
    }

    /**
     * 检查路线、房间集合、物品的唯一归属以及饼干与负重上限的关系.
     *
     * @param campus 用于核对快照的校园地图
     * @throws IllegalArgumentException 如果快照与地图或游戏规则不符
     */
    private void validate(final Campus campus) {
        validateRoute(campus);
        if (!roomItems.keySet().equals(campus.getRoomIds())) {
            throw new IllegalArgumentException("Invalid set of rooms.");
        }

        // 初始物品只能出现在背包或某个房间中的一个位置。
        Set<String> remaining = new HashSet<>(campus.getItemIds());
        checkItems(inventory, remaining);
        for (Map.Entry<String, List<String>> entry : roomItems.entrySet()) {
            if (campus.getRoom(entry.getKey()) instanceof TeleportRoom
                    && !entry.getValue().isEmpty()) {
                throw new IllegalArgumentException("Items in teleport room.");
            }
            checkItems(entry.getValue(), remaining);
        }

        // 唯一可从游戏中消失的物品是已食用的魔法饼干。
        int limit = Player.DEFAULT_MAX_WEIGHT;
        for (String id : remaining) {
            if (!campus.getItem(id).isMagicCookie()) {
                throw new IllegalArgumentException("Missing item: " + id);
            }
            limit += Player.COOKIE_BONUS;
        }
        if (maxWeightInGrams != limit) {
            throw new IllegalArgumentException("Inconsistent weight limit.");
        }
    }

    /**
     * 从当前位置沿回退顺序核对每一步，确保整条路线从起点出发.
     *
     * @param campus 用于检查出口及传送目标的校园地图
     * @throws IllegalArgumentException 如果房间未知或路线不可达
     */
    private void validateRoute(final Campus campus) {
        Room destination = campus.getRoom(currentRoomId);
        for (String id : roomHistory) {
            Room origin = campus.getRoom(id);
            if (!origin.canMoveTo(destination)) {
                throw new IllegalArgumentException("Invalid movement history.");
            }
            destination = origin;
        }
        if (destination != campus.getStartingRoom()) {
            throw new IllegalArgumentException("Invalid starting room.");
        }
    }

    /**
     * 从尚未核对的物品中逐件移除当前列表中的物品.
     *
     * @param ids 一个房间或背包中的物品标识
     * @param remaining 尚未在任何位置出现的物品标识
     * @throws IllegalArgumentException 如果物品未知或重复出现
     */
    private static void checkItems(final List<String> ids,
                                   final Set<String> remaining) {
        for (String id : ids) {
            if (!remaining.remove(id)) {
                throw new IllegalArgumentException(
                        "Unknown or duplicate item: " + id);
            }
        }
    }

    /**
     * 获取玩家姓名.
     *
     * @return 快照记录的姓名
     */
    String getPlayerName() {
        return playerName;
    }

    /**
     * 获取当前位置.
     *
     * @return 当前房间的固定标识
     */
    String getCurrentRoomId() {
        return currentRoomId;
    }

    /**
     * 获取玩家的负重上限.
     *
     * @return 以克为单位的负重上限
     */
    int getMaxWeightInGrams() {
        return maxWeightInGrams;
    }

    /**
     * 获取移动历史.
     *
     * @return 按回退顺序排列的只读房间标识列表
     */
    List<String> getRoomHistory() {
        return roomHistory;
    }

    /**
     * 获取背包内容.
     *
     * @return 按拾取顺序排列的只读物品标识列表
     */
    List<String> getInventory() {
        return inventory;
    }

    /**
     * 获取各房间的物品分布.
     *
     * @return 只读映射，每个房间的物品列表均按放入顺序排列且只读
     */
    Map<String, List<String>> getRoomItems() {
        return roomItems;
    }

    /**
     * 读取储物柜状态.
     *
     * @return 已打开时返回 true
     */
    boolean isLockerOpen() {
        return lockerOpen;
    }

    /**
     * 比较影响继续游戏的状态，不比较运行时对象的引用.
     *
     * @param other 进入本局或读取自动存档时的快照
     * @return 玩家、移动历史、储物柜及全部物品分布均相同时返回 true
     */
    boolean hasSameProgress(final GameSnapshot other) {
        return other != null && playerName.equals(other.playerName)
                && currentRoomId.equals(other.currentRoomId)
                && maxWeightInGrams == other.maxWeightInGrams
                && lockerOpen == other.lockerOpen
                && roomHistory.equals(other.roomHistory)
                && inventory.equals(other.inventory)
                && roomItems.equals(other.roomItems);
    }
}
