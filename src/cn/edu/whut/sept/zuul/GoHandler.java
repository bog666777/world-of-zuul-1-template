package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code go} 命令，检查移动方向并显示移动结果.
 *
 * <p>处理器检查玩家是否给出方向，再调用 {@link Game#tryMove(String)}。
 * {@link Player} 负责更新位置，处理器在发生传送时额外显示提示。
 *
 * @author 彭鸿伟
 * @version 1.0.0
 */
final class GoHandler implements CommandHandler {

    /** 创建移动命令处理器. */
    GoHandler() {
    }

    /**
     * 尝试沿命令指定的方向移动，成功后显示实际到达的房间并按设置列出物品.
     *
     * @param command 移动命令，只接受一个方向
     * @param game 转交移动请求并显示移动结果的游戏实例
     * @return 始终返回 {@code false}，移动结束后继续等待输入
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            // 方向缺失时保留当前位置，下一行仍作为一条新命令读取。
            game.printLine("Go where?");
            return false;
        }
        if (command.hasExtraWords()) {
            game.printLine("Type 'go <direction>'.");
            return false;
        }

        String direction = command.getSecondWord();
        Room entrance = game.getCurrentRoom().getExit(direction);
        Room destination = game.tryMove(direction);
        if (destination == null) {
            game.printLine("There is no door!");
        } else {
            // 比较出口与实际到达的房间，无需再次调用 enter 选择目标。
            if (entrance != null && entrance != destination) {
                game.printLine("Blue light floods the doorway. "
                        + "The floor drops away.");
                game.printLine("You have been teleported!");
            }
            game.showArrival(destination);
        }

        return false;
    }
}
