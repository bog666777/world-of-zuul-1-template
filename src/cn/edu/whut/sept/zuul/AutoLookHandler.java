package cn.edu.whut.sept.zuul;

import java.sql.SQLException;

/**
 * 处理 {@code autolook} 命令，设置到达房间时是否自动列出物品.
 *
 * <p>关闭自动查看后，玩家仍可使用 {@code look} 主动查看房间。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
final class AutoLookHandler implements CommandHandler {

    /** 创建自动查看物品命令处理器. */
    AutoLookHandler() {
    }

    /**
     * 检查开关参数并保存设置，失败时保留原有状态.
     *
     * @param command 自动查看命令，接受 {@code on} 或 {@code off}
     * @param game 负责保存设置并显示结果的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        String option = command.getSecondWord();
        boolean enabled = "on".equals(option);
        if (command.hasExtraWords() || (!enabled && !"off".equals(option))) {
            game.printLine("Type 'autolook on' or 'autolook off'.");
            return false;
        }
        try {
            game.setAutoLook(enabled);
            game.printLine("Auto-look is " + option + ".");
        } catch (SQLException error) {
            game.printLine("Could not save auto-look. "
                    + "Your setting is unchanged.");
        }
        return false;
    }
}
