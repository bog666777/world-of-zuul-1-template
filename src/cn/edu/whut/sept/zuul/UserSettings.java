package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 记录新游戏使用的玩家姓名以及是否自动显示房间物品.
 *
 * <p>设置独立于各份存档。存档中的姓名属于保存时的玩家，
 * 读档后仍可使用这里的姓名开始下一局游戏。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
final class UserSettings {
    /** 初次使用时以 Player 为姓名，关闭自动查看物品功能. */
    static final UserSettings DEFAULTS = new UserSettings("Player", false);

    /** 开始新游戏时使用的玩家姓名. */
    private final String playerName;

    /** 进入房间后是否自动显示其中的物品. */
    private final boolean autoLookEnabled;

    /**
     * 创建一份只读的用户设置.
     *
     * @param name 新游戏使用的玩家姓名
     * @param enabled 是否开启自动查看物品功能
     * @throws NullPointerException 如果姓名为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空白或包含控制字符
     */
    UserSettings(final String name, final boolean enabled) {
        playerName = normalizePlayerName(name);
        autoLookEnabled = enabled;
    }

    /**
     * 检查姓名，避免将空白姓名或控制字符写入设置或显示在终端.
     *
     * @param name 待检查的姓名
     * @return 姓名可用时返回 {@code true}
     */
    static boolean isValidPlayerName(final String name) {
        return name != null && !name.isBlank()
                && name.codePoints().noneMatch(Character::isISOControl);
    }

    /**
     * 校验姓名并去除首尾空白，保留姓名中的大小写.
     *
     * @param name 玩家提供的姓名
     * @return 去除首尾空白的姓名
     * @throws NullPointerException 如果姓名为 {@code null}
     * @throws IllegalArgumentException 如果姓名为空白或包含控制字符
     */
    static String normalizePlayerName(final String name) {
        Objects.requireNonNull(name, "name");
        if (!isValidPlayerName(name)) {
            throw new IllegalArgumentException("Invalid player name.");
        }
        return name.strip();
    }

    /**
     * 获取开始新游戏时使用的玩家姓名.
     *
     * @return 用户设置中的姓名
     */
    String getPlayerName() {
        return playerName;
    }

    /**
     * 查询进入房间后是否自动显示物品.
     *
     * @return 开启自动查看物品功能时返回 {@code true}
     */
    boolean isAutoLookEnabled() {
        return autoLookEnabled;
    }
}
