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
final class SaveHandler implements CommandHandler {

    /** 创建存档命令处理器，执行命令时使用本局游戏的数据库. */
    SaveHandler() {
    }

    /**
     * 检查存档名，保存快照并向玩家显示操作结果.
     *
     * @param command 玩家输入的存档命令，可附带一个存档名
     * @param game 提供当前进度并显示保存结果的游戏实例
     * @return 始终返回 {@code false}，继续等待下一条命令
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        String slot = command.hasSecondWord()
                ? command.getSecondWord() : Game.DEFAULT_SLOT;
        if (command.hasExtraWords() || slot.isEmpty()
                || slot.chars().anyMatch(Character::isWhitespace)
                || slot.chars().anyMatch(Character::isISOControl)) {
            game.printLine("Type 'save' or 'save <name>' "
                    + "with a single word for the name.");
            return false;
        }

        try {
            game.saveGame(slot);
            game.printLine("Game saved to slot '" + slot + "'.");
        } catch (IllegalArgumentException error) {
            game.printLine("The current game state cannot be saved.");
        } catch (SQLException error) {
            game.printLine("Could not save the game. "
                    + "Check database access and try again.");
        }
        return false;
    }
}
