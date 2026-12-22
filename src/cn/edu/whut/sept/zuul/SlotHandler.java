package cn.edu.whut.sept.zuul;

/**
 * 为 {@code save} 和 {@code load} 命令提供一致的存档名规则.
 *
 * <p>省略名称时使用默认存档。指定名称时只接受一个不含控制字符的单词，
 * 保留输入的大小写。参数有误时只提示用法，不读写数据库。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
abstract class SlotHandler implements CommandHandler {

    /** 由保存和读取进度的处理器调用. */
    SlotHandler() {
    }

    /**
     * 解析存档名，参数合法时交给具体的处理器执行.
     *
     * @param command 玩家输入的存档或读档命令
     * @param game 本次命令所属的游戏实例
     * @return 始终返回 {@code false}，继续等待下一条命令
     */
    @Override
    public final boolean execute(final Command command, final Game game) {
        String slot = command.hasSecondWord()
                ? command.getSecondWord() : Game.DEFAULT_SLOT;
        if (command.hasExtraWords() || slot.isEmpty()
                || slot.chars().anyMatch(Character::isWhitespace)
                || slot.chars().anyMatch(Character::isISOControl)) {
            String word = command.getCommandWord();
            game.printLine("Type '" + word + "' or '" + word + " <name>' "
                    + "with a single word for the name.");
        } else {
            handleSlot(slot, game);
        }
        return false;
    }

    /**
     * 使用已检查的存档名执行操作并显示结果.
     *
     * @param slot 默认或玩家指定的存档名
     * @param game 当前游戏实例
     */
    abstract void handleSlot(String slot, Game game);
}
