package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code go} 命令，检查移动方向并显示移动结果.
 *
 * <p>玩家的位置由 {@link Game} 维护。处理器只在玩家给出方向后
 * 调用 {@link Game#tryMove(String)}，根据返回的房间判断移动是否成功。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class GoHandler implements CommandHandler {

    /** 创建移动命令处理器，玩家位置由执行命令时传入的游戏实例维护. */
    GoHandler() {
    }

    /**
     * 尝试沿命令指定的方向移动，成功后显示目标房间的描述和出口.
     *
     * @param command 移动命令，第二个单词为移动方向
     * @param game 记录玩家当前位置的游戏实例
     * @return 始终返回 {@code false}，移动结束后继续等待输入
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            // 方向缺失时保留当前位置，下一行仍作为一条新命令读取。
            System.out.println("Go where?");
            return false;
        }

        String direction = command.getSecondWord();
        Room nextRoom = game.tryMove(direction);
        if (nextRoom == null) {
            System.out.println("There is no door!");
        } else {
            System.out.println(nextRoom.getLongDescription());
        }

        return false;
    }
}
