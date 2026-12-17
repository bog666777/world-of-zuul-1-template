package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code quit} 命令，只有在命令不带参数时才请求结束游戏.
 *
 * <p>例如，输入 {@code quit now} 会显示 {@code Quit what?}，
 * 随后主循环继续等待下一条命令。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class QuitHandler implements CommandHandler {

    /** 创建退出命令处理器，各轮退出请求独立判断. */
    QuitHandler() {
    }

    /**
     * 检查退出命令是否带有多余的参数.
     *
     * @param command 玩家输入的退出命令
     * @param game 当前游戏实例，退出判断只取决于命令参数
     * @return 没有第二个单词时返回 {@code true}，否则返回 {@code false}
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            System.out.println("Quit what?");
            return false;
        }
        return true;
    }
}
