package cn.edu.whut.sept.zuul;

/**
 * 定义游戏命令的统一执行方式.
 *
 * <p>{@link Game} 根据命令词从 {@link CommandWords} 取得处理器。
 * 处理器负责解释命令参数，并将是否结束游戏的决定返回给主循环。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
interface CommandHandler {

    /**
     * 在当前游戏中执行一条已识别的命令.
     *
     * @param command 包含命令词和可选参数的解析结果
     * @param game 本次命令所属的游戏实例
     * @return 需要结束游戏时返回 {@code true}，继续游戏时返回 {@code false}
     */
    boolean execute(Command command, Game game);
}
