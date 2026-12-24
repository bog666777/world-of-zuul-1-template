package cn.edu.whut.sept.zuul;

import java.sql.SQLException;

/**
 * 处理 {@code name} 命令，为当前玩家和以后的新游戏设置姓名.
 *
 * <p>例如，输入 {@code name Xiaoming} 将姓名改为 Xiaoming。
 * 已有存档保持原样，读档时仍使用保存进度时的姓名。
 *
 * @author 彭鸿伟
 * @version 0.8.1-SNAPSHOT
 */
final class NameHandler implements CommandHandler {

    /** 创建玩家改名命令处理器. */
    NameHandler() {
    }

    /**
     * 检查姓名和参数个数，保存成功后显示新姓名.
     *
     * @param command 改名命令，姓名须通过 {@link Command#hasValidNameArgument()}
     * @param game 负责保存姓名并更新玩家的游戏实例
     * @return 始终返回 {@code false}，改名后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasValidNameArgument()) {
            game.printLine("Type 'name <player>'. "
                    + "Use one word without hidden spaces.");
            return false;
        }

        String name = command.getSecondWord();
        try {
            game.changePlayerName(name);
            game.printLine("Player name set to " + name
                    + " for this game and new games.");
        } catch (SQLException error) {
            game.printLine("Could not save the name. "
                    + "Your name is unchanged.");
        }
        return false;
    }
}
