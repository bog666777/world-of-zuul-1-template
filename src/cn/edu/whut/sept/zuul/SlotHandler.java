package cn.edu.whut.sept.zuul;

/**
 * 为 {@code save} 和 {@code load} 命令提供一致的存档名规则.
 *
 * <p>省略名称时使用默认存档。指定名称时使用与改名命令相同的检查规则，
 * 保留输入的大小写。参数有误时只提示用法，不读写数据库。
 *
 * @author 彭鸿伟
 * @version 0.8.1-SNAPSHOT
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
        if (!command.hasSecondWord() && !command.hasExtraWords()) {
            handleSlot(Game.DEFAULT_SLOT, game);
        } else if (command.hasValidNameArgument()) {
            handleSlot(command.getSecondWord(), game);
        } else {
            String word = command.getCommandWord();
            game.printLine("Type '" + word + "' or '" + word + " <name>'. "
                    + "Use one word without hidden spaces.");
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
