package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * 表示一名玩家，记录姓名、当前位置、移动历史及背包中的物品.
 *
 * <p>玩家每次沿出口成功移动时，都会记录离开的房间。
 * 进入传送房间时直接到达传送目标，传送房间本身不计入移动历史。
 * 调用 {@link #tryGoBack()} 可以按相反的顺序逐步返回先前经过的房间。
 * 移动和回退均保留玩家当前携带的物品。
 * 背包按拾取顺序保存物品，只限制总重量，不限制件数。
 *
 * @author 彭鸿伟
 * @version 1.0.0
 */
public final class Player {

    /** 拾取物品的结果，供命令处理器选择相应的提示信息. */
    public enum TakeResult {
        /** 已将物品从房间移入背包. */
        TAKEN,
        /** 当前房间没有指定名称的物品. */
        NOT_FOUND,
        /** 拾取后会超过玩家的负重上限. */
        TOO_HEAVY
    }

    /** 尝试食用魔法饼干的结果. */
    public enum EatResult {
        /** 已食用一块饼干并提高负重上限. */
        EATEN,
        /** 背包中没有魔法饼干. */
        NOT_CARRIED,
        /** 无法再提高负重上限，保留背包中的饼干. */
        LIMIT_REACHED
    }

    /** 食用一块魔法饼干可增加的负重，单位为克. */
    static final int COOKIE_BONUS = 300;

    /** 默认负重上限，单位为克. */
    static final int DEFAULT_MAX_WEIGHT = 700;

    /** 去除首尾空白后的玩家姓名. */
    private String name;

    /** 玩家当前所在的房间，也是下一次移动的起点. */
    private Room currentRoom;

    /** 按后进先出顺序保存玩家离开的房间，保留重复经过的房间. */
    private final Deque<Room> roomHistory = new ArrayDeque<>();

    /** 按拾取顺序保存的随身物品，允许同名物品共存. */
    private final List<Item> inventory = new ArrayList<>();

    /** 玩家可以携带的最大总重量，单位为克. */
    private int maxWeightInGrams;

    /**
     * 使用默认负重上限创建一名玩家并设置起始位置.
     *
     * @param playerName 玩家姓名
     * @param startingRoom 游戏开始时玩家所在的房间
     * @throws NullPointerException 如果姓名或起始房间为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空字符串或仅包含空白字符
     */
    public Player(final String playerName, final Room startingRoom) {
        this(playerName, startingRoom, DEFAULT_MAX_WEIGHT);
    }

    /**
     * 创建一名背包为空的玩家，并指定负重上限.
     *
     * @param playerName 玩家姓名
     * @param startingRoom 游戏开始时玩家所在的房间
     * @param limitInGrams 负重上限，单位为克
     * @throws NullPointerException 如果姓名或起始房间为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空白或负重上限为负数
     */
    public Player(final String playerName, final Room startingRoom,
                  final int limitInGrams) {
        restoreState(playerName, startingRoom, limitInGrams,
                List.of(), List.of());
    }

    /**
     * 设置玩家初始状态或恢复已核对过房间和物品归属的快照.
     *
     * <p>先检查所有参数，再替换玩家状态。历史按栈顶到栈底的顺序恢复，
     * 背包保留原有顺序，恢复过程不会触发移动、拾取或食用操作。
     *
     * @param playerName 玩家姓名
     * @param location 玩家所在的房间
     * @param limitInGrams 负重上限，单位为克
     * @param history 下一次回退的房间排在最前的移动历史
     * @param carried 按拾取顺序排列的背包物品
     * @throws NullPointerException 如果参数或列表元素为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空白、负重上限为负或背包超重
     */
    void restoreState(final String playerName, final Room location,
                      final int limitInGrams, final List<Room> history,
                      final List<Item> carried) {
        String newName = Objects.requireNonNull(
                playerName, "playerName").strip();
        if (newName.isEmpty()) {
            throw new IllegalArgumentException("A player needs a name.");
        }
        Objects.requireNonNull(location, "location");
        if (limitInGrams < 0) {
            throw new IllegalArgumentException(
                    "The weight limit cannot be negative.");
        }
        List<Room> route = List.copyOf(history);
        List<Item> contents = List.copyOf(carried);
        long weight = contents.stream().mapToLong(Item::getWeightInGrams).sum();
        if (weight > limitInGrams) {
            throw new IllegalArgumentException("Overloaded backpack.");
        }

        name = newName;
        currentRoom = location;
        maxWeightInGrams = limitInGrams;
        roomHistory.clear();
        roomHistory.addAll(route);
        inventory.clear();
        inventory.addAll(contents);
    }

    /**
     * 获取依次执行 {@code back} 时将返回的房间.
     *
     * @return 按回退顺序排列的只读副本，保留重复经过的房间
     */
    List<Room> getRoomHistory() {
        return List.copyOf(roomHistory);
    }

    /**
     * 获取玩家的姓名.
     *
     * @return 当前玩家的姓名，已去除首尾空白
     */
    public String getName() {
        return name;
    }

    /**
     * 使用用户设置中的姓名为当前玩家改名，保留位置、历史及背包状态.
     *
     * @param playerName 玩家指定的新姓名
     * @throws NullPointerException 如果姓名为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空白或包含控制字符
     */
    void rename(final String playerName) {
        name = UserSettings.normalizePlayerName(playerName);
    }

    /**
     * 获取玩家当前所在的房间.
     *
     * @return 玩家当前所在的房间
     */
    public Room getCurrentRoom() {
        return currentRoom;
    }

    /**
     * 沿指定方向尝试移动，成功时记录离开的房间.
     *
     * <p>通过 {@link Room#enter()} 确定玩家实际到达的房间。
     * 一次移动只记录一次出发位置，没有对应出口时位置和历史均保持不变。
     *
     * @param direction 玩家指定的移动方向
     * @return 移动成功时返回实际到达的房间，没有对应出口时返回 {@code null}
     */
    public Room tryMove(final String direction) {
        Room entrance = currentRoom.getExit(direction);
        if (entrance == null) {
            return null;
        }

        Room destination = entrance.enter();
        roomHistory.push(currentRoom);
        currentRoom = destination;
        return currentRoom;
    }

    /**
     * 根据最近一次尚未回退的移动记录返回上一个房间.
     *
     * <p>每次成功回退只移除一条记录，无需房间之间存在反向出口。
     * 移动历史为空时，玩家留在当前房间。
     *
     * @return 回退后所在的房间，移动历史为空时返回 {@code null}
     */
    public Room tryGoBack() {
        if (roomHistory.isEmpty()) {
            return null;
        }
        currentRoom = roomHistory.pop();
        return currentRoom;
    }

    /**
     * 按拾取顺序获取玩家携带的物品.
     *
     * @return 当前背包内容的只读副本
     */
    public List<Item> getItems() {
        return List.copyOf(inventory);
    }

    /**
     * 获取玩家的负重上限.
     *
     * @return 允许携带的最大总重量，单位为克
     */
    public int getMaxWeightInGrams() {
        return maxWeightInGrams;
    }

    /**
     * 计算玩家当前携带的物品总重量.
     *
     * @return 随身物品的总重量，单位为克，背包为空时返回零
     */
    public int getCarriedWeightInGrams() {
        int total = 0;
        for (Item item : inventory) {
            total += item.getWeightInGrams();
        }
        return total;
    }

    /**
     * 从当前房间拾取第一件名称匹配的物品.
     *
     * <p>总重量恰好达到上限时允许拾取。拾取失败时保留物品原有顺序。
     *
     * @param itemName 要拾取的物品名称，区分大小写
     * @return 本次拾取的结果
     */
    public TakeResult takeItem(final String itemName) {
        return takeItems(itemName, 1);
    }

    /**
     * 按顺序选择一批同名物品，不足时不返回部分结果.
     *
     * @param source 来源清单
     * @param itemName 物品名称
     * @param count 请求件数
     * @return 选中的物品，失败时返回空列表
     */
    private List<Item> select(final List<Item> source, final String itemName,
                              final int count) {
        if (count <= 0 || count > source.size()) {
            return List.of();
        }
        List<Item> batch = source.stream()
                .filter(item -> item.getName().equals(itemName))
                .limit(count).toList();
        return batch.size() == count ? batch : List.of();
    }

    /**
     * 先核对数量和整批重量，再转移物品.
     *
     * @param itemName 物品名称
     * @param count 请求件数
     * @return 拾取结果
     */
    TakeResult takeItems(final String itemName, final int count) {
        List<Item> batch = select(currentRoom.getItems(), itemName, count);
        if (batch.isEmpty()) {
            return TakeResult.NOT_FOUND;
        }
        long total = batch.stream().mapToLong(Item::getWeightInGrams).sum();
        if (total > maxWeightInGrams - getCarriedWeightInGrams()) {
            return TakeResult.TOO_HEAVY;
        }
        batch.forEach(currentRoom::removeItem);
        inventory.addAll(batch);
        return TakeResult.TAKEN;
    }

    /**
     * 食用背包中最早拾取的一块魔法饼干，提高本局游戏的负重上限.
     *
     * <p>食用成功后移除该饼干，其他物品的顺序不变。
     * 若背包中没有魔法饼干或提高上限会导致整数溢出，则保留原有状态。
     *
     * @return 本次食用的结果
     */
    public EatResult eatCookie() {
        Iterator<Item> iterator = inventory.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().isMagicCookie()) {
                if (maxWeightInGrams > Integer.MAX_VALUE - COOKIE_BONUS) {
                    return EatResult.LIMIT_REACHED;
                }
                iterator.remove();
                maxWeightInGrams += COOKIE_BONUS;
                return EatResult.EATEN;
            }
        }
        return EatResult.NOT_CARRIED;
    }

    /**
     * 将背包中最早拾取的一件同名物品放入当前房间.
     *
     * @param itemName 要丢弃的物品名称，区分大小写
     * @return 成功丢弃时返回 {@code true}，未携带该物品时返回 {@code false}
     */
    public boolean dropItem(final String itemName) {
        return dropItems(itemName, 1);
    }

    /**
     * 将指定件数的同名物品放回当前房间.
     *
     * @param itemName 物品名称
     * @param count 请求件数
     * @return 数量足够且已全部放下时返回 true
     */
    boolean dropItems(final String itemName, final int count) {
        List<Item> batch = select(inventory, itemName, count);
        for (Item item : batch) {
            inventory.remove(item);
            currentRoom.addItem(item);
        }
        return !batch.isEmpty();
    }

    /**
     * 将背包中的全部物品按拾取顺序放入当前房间，并清空背包.
     *
     * @return 实际丢弃的物品件数，背包为空时返回零
     */
    public int dropAllItems() {
        int count = inventory.size();
        for (Item item : inventory) {
            currentRoom.addItem(item);
        }
        inventory.clear();
        return count;
    }
}
