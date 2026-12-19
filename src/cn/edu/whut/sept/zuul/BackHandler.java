package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code back} 命令，沿玩家的移动历史返回上一个房间.
 *
 * <p>每次调用 {@link Player#tryGoBack()} 最多回退一个房间。
 * 连续输入 {@code back} 可以逐步返回起点，无需沿反向出口移动。
 *
 * @author 彭鸿伟
 * @version 0.5.0-SNAPSHOT
 */
final class BackHandler implements CommandHandler {

    /** 创建房间回退命令处理器. */
    BackHandler() {
    }

    /**
     * 检查参数并尝试回退，成功后显示所在房间的描述和出口.
     *
     * <p>输入多余参数或没有可用的移动记录时，保留当前位置及移动历史。
     *
     * @param command 回退命令，不接受额外参数
     * @param game 提供当前玩家并显示回退结果的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'back' without an argument.");
            return false;
        }

        Room previousRoom = game.getPlayer().tryGoBack();
        if (previousRoom == null) {
            game.printLine("There is no previous room.");
        } else {
            game.printLine(previousRoom.getLongDescription());
        }
        return false;
    }
}
