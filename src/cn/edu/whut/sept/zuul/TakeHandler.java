package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code take} 命令，根据玩家的拾取结果显示提示.
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class TakeHandler implements CommandHandler {

    /** 创建拾取命令处理器. */
    TakeHandler() {
    }

    /**
     * 检查物品名称，并请求玩家从当前房间拾取指定物品.
     *
     * @param command 拾取命令，第二个单词为物品名称
     * @param game 提供当前玩家并显示拾取结果的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            game.printLine("Take what?");
            return false;
        }

        Player player = game.getPlayer();
        String name = command.getSecondWord();
        String message = switch (player.takeItem(name)) {
            case TAKEN -> "You take the " + name + ".";
            case NOT_FOUND -> "There is no " + name + " here.";
            case TOO_HEAVY -> "The " + name + " is too heavy. "
                    + "Your carrying limit is "
                    + player.getMaxWeightInGrams() + " g.";
        };
        game.printLine(message);
        return false;
    }
}
