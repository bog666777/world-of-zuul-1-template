package cn.edu.whut.sept.zuul;

import java.sql.SQLException;

/**
 * 处理 {@code save} 命令，将游戏进度保存到默认存档或指定名称的存档.
 *
 * <p>存档名使用一个单词，例如 {@code save lab}。同名存档会被替换。
 * 输入多个参数时拒绝保存，避免只使用第一个参数而覆盖其他进度。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
final class SaveHandler extends SlotHandler {

    /** 创建存档命令处理器，执行命令时使用本局游戏的数据库. */
    SaveHandler() {
    }

    /**
     * 保存当前快照并向玩家显示操作结果.
     *
     * @param slot 要写入的存档名
     * @param game 提供当前进度并显示保存结果的游戏实例
     */
    @Override
    void handleSlot(final String slot, final Game game) {
        try {
            game.saveGame(slot);
            game.printLine("Game saved to slot '" + slot + "'.");
        } catch (IllegalArgumentException error) {
            game.printLine("The current game state cannot be saved.");
        } catch (SQLException error) {
            game.printLine("Could not save the game. "
                    + "Check database access and try again.");
        }
    }
}
