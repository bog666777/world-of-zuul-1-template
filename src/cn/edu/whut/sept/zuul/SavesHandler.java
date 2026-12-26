package cn.edu.whut.sept.zuul;

import java.sql.SQLException;

/**
 * 列出当前身份的存档和保存时间.
 *
 * @author 彭鸿伟
 * @version 1.3.0-SNAPSHOT
 */
final class SavesHandler implements CommandHandler {

    /** 创建命令处理器. */
    SavesHandler() {
    }

    /**
     * 列出当前身份的存档和保存时间.
     *
     * @param command 玩家输入的命令
     * @param game 当前游戏
     * @return 始终返回 false，继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'saves' without an argument.");
        } else {
            try {
                game.listSaves();
            } catch (SQLException error) {
                game.printLine("Could not list saved games.");
            }
        }
        return false;
    }
}
