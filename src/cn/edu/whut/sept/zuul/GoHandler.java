package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code go} 命令，检查移动方向并显示移动结果.
 *
 * <p>处理器检查玩家是否给出方向，再调用 {@link Game#tryMove(String)}。
 * {@link Player} 负责更新位置，处理器根据返回的房间判断移动是否成功。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class GoHandler implements CommandHandler {

    /** 创建移动命令处理器. */
    GoHandler() {
    }

    /**
     * 尝试沿命令指定的方向移动，成功后显示目标房间的描述和出口.
     *
     * @param command 移动命令，第二个单词为移动方向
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

        String direction = command.getSecondWord();
        Room nextRoom = game.tryMove(direction);
        if (nextRoom == null) {
            game.printLine("There is no door!");
        } else {
            game.printLine(nextRoom.getLongDescription());
        }

        return false;
    }
}
