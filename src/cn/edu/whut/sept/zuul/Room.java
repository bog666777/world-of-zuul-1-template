package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 表示游戏地图中的一个地点，保存房间描述、出口及房间内的物品.
 *
 * <p>每个出口将一个方向映射到一个房间。连接是单向的，若需要原路返回，
 * 还要在相邻房间中另设反向出口。玩家的当前位置由 {@link Player} 维护。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
public class Room {
    /** 描述当前位置的短语，不包含出口列表. */
    private final String description;

    /** 额外的场景描写，普通测试房间可留空. */
    private final String scene;

    /** 以方向为键、相邻房间为值的出口映射. */
    private final Map<String, Room> exits;

    /** 按放入顺序保存房间内的物品，物品数量不设固定上限. */
    private final List<Item> items;

    /**
     * 创建一个尚未设置出口且没有物品的房间.
     *
     * @param roomDescription 房间的位置描述，例如 {@code in a lecture theater}
     */
    public Room(final String roomDescription) {
        this(roomDescription, "");
    }

    /**
     * 创建带有场景描写的房间.
     *
     * @param roomDescription 位置短语
     * @param detail 到达或查看时显示的场景
     */
    Room(final String roomDescription, final String detail) {
        scene = detail;
        this.description = roomDescription;
        exits = new HashMap<>();
        items = new ArrayList<>();
    }

    /**
     * 确定玩家进入房间后实际到达的地点.
     *
     * <p>普通房间直接返回自身，特殊房间可重写此方法来选择其他地点。
     * 查询出口时不会调用此方法，也不会改变玩家的位置或移动历史。
     *
     * @return 玩家进入后所在的房间
     */
    public Room enter() {
        return this;
    }

    /**
     * 检查从当前房间出发能否通过一次移动到达指定房间.
     *
     * <p>用于核对移动历史，只检查出口及可能的落点，不执行传送。
     *
     * @param destination 需要核对的目的地
     * @return 存在通向该目的地的出口时返回 {@code true}
     */
    boolean canMoveTo(final Room destination) {
        for (Room exit : exits.values()) {
            if (exit != null && exit.canLeadTo(destination)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断进入当前房间是否可能到达指定地点，普通房间只会到达自身.
     *
     * @param destination 需要核对的目的地
     * @return 目的地为当前房间时返回 {@code true}
     */
    boolean canLeadTo(final Room destination) {
        return this == destination;
    }

    /**
     * 按快照中的顺序替换房间物品，保留房间描述和出口.
     *
     * @param contents 本局地图中应放在该房间的物品
     * @throws NullPointerException 如果列表或其中的元素为 {@code null}
     */
    void replaceItems(final List<Item> contents) {
        List<Item> restored = List.copyOf(contents);
        items.clear();
        items.addAll(restored);
    }

    /**
     * 将一件物品放入房间，保留已放入的同名物品.
     *
     * @param item 需要放入房间的物品
     * @throws NullPointerException 如果物品为 {@code null}
     */
    public void addItem(final Item item) {
        items.add(Objects.requireNonNull(item, "item"));
    }

    /**
     * 按放入顺序获取房间内的全部物品.
     *
     * @return 当前物品列表的只读副本，房间内没有物品时返回空列表
     */
    public List<Item> getItems() {
        return List.copyOf(items);
    }

    /**
     * 计算当前房间内所有物品的总重量.
     *
     * <p>房间没有负重上限，使用 {@code long} 累加，避免总重量超过 {@code int} 的范围时溢出。
     *
     * @return 以克为单位的物品总重量，房间内没有物品时返回零
     */
    public long getTotalItemWeightInGrams() {
        return items.stream().mapToLong(Item::getWeightInGrams).sum();
    }

    /**
     * 按放入顺序查找第一件同名物品，供玩家在拾取前检查负重.
     *
     * @param itemName 要查找的物品名称，区分大小写
     * @return 第一件匹配的物品，未找到时返回 {@code null}
     */
    Item findItem(final String itemName) {
        for (Item item : items) {
            if (item.getName().equals(itemName)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 从房间移除玩家已检查过的物品，保留其他同名物品.
     *
     * @param item 需要移除的物品
     * @return 移除成功时返回 {@code true}，物品不在房间时返回 {@code false}
     */
    boolean removeItem(final Item item) {
        return items.remove(item);
    }

    /**
     * 为当前房间设置一个通往相邻房间的出口.
     *
     * <p>同一方向只能对应一个目标房间。再次设置相同方向时，
     * 新的目标房间会替换原有目标，其他方向的出口保持不变。
     *
     * @param direction 从当前房间离开的方向，例如 {@code east}
     * @param neighbor 沿该方向到达的房间
     */
    public void setExit(final String direction, final Room neighbor) {
        exits.put(direction, neighbor);
    }

    /**
     * 获取创建房间时提供的位置描述.
     *
     * @return 不包含出口列表的房间描述
     */
    public String getShortDescription() {
        return description;
    }

    /**
     * 生成玩家进入房间时看到的完整信息.
     *
     * @return 第一行为当前位置描述，第二行为以 {@code Exits:} 开头的出口列表
     */
    public String getLongDescription() {
        return "You are " + description + ".\n" + getExitString()
                + (scene.isEmpty() ? "" : "\n" + scene);
    }

    /**
     * 从出口映射中提取所有可用方向，生成出口列表.
     *
     * @return 以 {@code Exits:} 开头的方向列表，没有出口时仅返回该前缀
     */
    private String getExitString() {
        StringBuilder result = new StringBuilder("Exits:");
        // 出口方向取自映射的键，HashMap 不保证这些方向的显示顺序。
        for (String exit : exits.keySet()) {
            result.append(' ').append(exit);
        }
        return result.toString();
    }

    /**
     * 查询指定方向通往的房间. 查询本身不会改变玩家位置。
     *
     * @param direction 需要查询的出口方向
     * @return 该方向连接的房间，没有对应出口时返回 {@code null}
     */
    public Room getExit(final String direction) {
        return exits.get(direction);
    }
}
