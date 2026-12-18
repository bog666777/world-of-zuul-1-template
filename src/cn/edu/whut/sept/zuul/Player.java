package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 表示一名玩家，记录姓名及当前所在的房间.
 *
 * <p>玩家从指定房间出发，沿当前房间的出口移动。
 * 移动只改变这名玩家的位置，不修改房间的出口及物品。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
public final class Player {

    /** 去除首尾空白后的玩家姓名. */
    private final String name;

    /** 玩家当前所在的房间，也是下一次移动的起点. */
    private Room currentRoom;

    /**
     * 创建一名玩家并设置起始位置.
     *
     * @param playerName 玩家姓名
     * @param startingRoom 游戏开始时玩家所在的房间
     * @throws NullPointerException 如果姓名或起始房间为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空字符串或仅包含空白字符
     */
    public Player(final String playerName, final Room startingRoom) {
        name = Objects.requireNonNull(playerName, "playerName").strip();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("A player needs a name.");
        }
        currentRoom = Objects.requireNonNull(startingRoom, "startingRoom");
    }

    /**
     * 获取玩家的姓名.
     *
     * @return 创建玩家时指定的姓名，已去除首尾空白
     */
    public String getName() {
        return name;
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
     * 沿指定方向尝试移动，没有对应出口时留在原房间.
     *
     * @param direction 玩家指定的移动方向
     * @return 移动成功时返回目标房间，没有对应出口时返回 {@code null}
     */
    public Room tryMove(final String direction) {
        Room nextRoom = currentRoom.getExit(direction);
        if (nextRoom != null) {
            currentRoom = nextRoom;
        }
        return nextRoom;
    }
}
