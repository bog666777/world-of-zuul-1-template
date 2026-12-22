package cn.edu.whut.sept.zuul;

import java.sql.SQLException;

/**
 * 处理 {@code load} 命令，从默认存档或指定名称的存档恢复游戏进度.
 *
 * <p>例如，输入 {@code load lab} 可恢复先前用 {@code save lab} 保存的进度。
 * 恢复成功后显示所在房间及出口，玩家可沿存档中的移动历史继续回退。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
final class LoadHandler extends SlotHandler {

    /** 创建读档命令处理器，执行命令时使用本局游戏的数据库. */
    LoadHandler() {
    }

    /**
     * 恢复指定进度，区分存档不存在、快照无效和读取失败的情况.
     *
     * @param slot 要读取的存档名
     * @param game 负责恢复进度并显示结果的游戏实例
     */
    @Override
    void handleSlot(final String slot, final Game game) {
        try {
            if (!game.loadGame(slot)) {
                game.printLine("No saved game in slot '" + slot + "'.");
                return;
            }
        } catch (IllegalArgumentException error) {
            game.printLine("Invalid save in slot '" + slot + "'. "
                    + "Your current game is unchanged.");
            return;
        } catch (SQLException error) {
            game.printLine("Could not read slot '" + slot + "'. "
                    + "Your current game is unchanged.");
            return;
        }
        game.printLine("Game loaded from slot '" + slot + "'.");
        game.printLine(game.getCurrentRoom().getLongDescription());
    }
}
