package cn.edu.whut.sept.zuul;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * 表示每次进入时将玩家随机传送到一个普通房间的地点.
 *
 * <p>构造时按顺序保存候选房间，同一房间只保留一次，避免重复配置影响选择概率。
 * 只有调用 {@link #enter()} 时才选择目标，查看房间描述或查询出口不会触发传送。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
public final class TeleportRoom extends Room {
    /** 可供选择的普通房间，按首次出现的顺序保存. */
    private final List<Room> destinations;

    /** 每次进入时用于选取目标房间的随机数生成器. */
    private final RandomGenerator random;

    /**
     * 使用指定的候选房间及随机数生成器创建传送房间.
     *
     * @param roomDescription 传送房间的位置描述
     * @param candidates 可到达的普通房间，至少包含一个房间
     * @param generator 选择目标房间的随机数生成器
     * @throws NullPointerException 如果候选列表、列表元素或随机数生成器为空引用
     * @throws IllegalArgumentException 如果候选列表为空或含有传送房间
     */
    public TeleportRoom(final String roomDescription,
                        final List<Room> candidates,
                        final RandomGenerator generator) {
        super(roomDescription);
        random = Objects.requireNonNull(generator, "generator");
        destinations = List.copyOf(new LinkedHashSet<>(candidates));
        if (destinations.isEmpty()) {
            throw new IllegalArgumentException(
                    "A teleport room needs at least one destination.");
        }
        // 禁止将传送房间设为目标，避免一次移动触发连续传送。
        if (destinations.stream().anyMatch(TeleportRoom.class::isInstance)) {
            throw new IllegalArgumentException(
                    "A teleport room cannot be a destination.");
        }
    }

    /**
     * 检查历史中的目的地是否为候选房间，保留下一次传送的随机选择.
     *
     * @param destination 需要核对的目的地
     * @return 目的地属于传送目标范围时返回 {@code true}
     */
    @Override
    boolean canLeadTo(final Room destination) {
        return destinations.contains(destination);
    }

    /**
     * 从候选房间中等概率地选择本次传送的目标.
     *
     * @return 地图中已有的目标房间，保留该房间的出口和物品
     */
    @Override
    public Room enter() {
        return destinations.get(random.nextInt(destinations.size()));
    }
}
