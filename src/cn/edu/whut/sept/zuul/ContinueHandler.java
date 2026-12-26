package cn.edu.whut.sept.zuul;

import java.sql.SQLException;

/**
 * 恢复当前身份最近一次自动保存的游戏.
 *
 * @author 彭鸿伟
 * @version 1.3.0-SNAPSHOT
 */
final class ContinueHandler implements CommandHandler {

    /** 创建命令处理器. */
    ContinueHandler() {
    }

    /**
     * 恢复当前身份最近一次自动保存的游戏.
     *
     * @param command 玩家输入的命令
     * @param game 当前游戏
     * @return 始终返回 false，继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'continue' without an argument.");
            return false;
        }
        try {
            if (game.loadGame(Game.AUTO_SLOT)) {
                game.printLine("Resumed your auto-save.");
                game.showArrival(game.getCurrentRoom());
            } else {
                game.printLine("No auto-save yet. "
                        + "Type 'saves' to check for manual saves.");
            }
        } catch (SQLException | IllegalArgumentException error) {
            game.printLine("Could not resume. Current game unchanged.");
        }
        return false;
    }
}
