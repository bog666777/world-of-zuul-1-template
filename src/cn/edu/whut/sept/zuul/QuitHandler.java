package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code quit} 命令，只有在命令不带参数时才显示告别信息并请求结束游戏.
 *
 * <p>例如，输入 {@code quit now} 会显示 {@code Quit what?}，
 * 随后主循环继续等待下一条命令。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
final class QuitHandler implements CommandHandler {

    /** 创建退出命令处理器，各轮退出请求独立判断. */
    QuitHandler() {
    }

    /**
     * 检查参数，在主动退出时尝试自动保存并显示告别信息.
     *
     * @param command 玩家输入的退出命令
     * @param game 用于显示告别信息或参数错误提示的游戏实例
     * @return 没有第二个单词时返回 {@code true}，否则返回 {@code false}
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Quit what?");
            return false;
        }
        game.autoSave();
        game.printLine("Thank you for playing.  Good bye.");
        return true;
    }
}
