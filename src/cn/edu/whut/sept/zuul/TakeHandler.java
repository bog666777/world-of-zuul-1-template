package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code take} 命令，根据玩家的拾取结果显示提示.
 *
 * @author 彭鸿伟
 * @version 0.8.1-SNAPSHOT
 */
final class TakeHandler implements CommandHandler {

    /** 创建拾取命令处理器. */
    TakeHandler() {
    }

    /**
     * 检查物品名称，并请求玩家从当前房间拾取指定物品.
     *
     * @param command 拾取命令，只接受一个物品名称
     * @param game 提供当前玩家并显示拾取结果的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            game.printLine("Take what?");
            return false;
        }
        if (command.hasExtraWords()) {
            game.printLine("Type 'take <item>'.");
            return false;
        }

        Player player = game.getPlayer();
        String name = command.getSecondWord();
        Player.TakeResult result = player.takeItem(name);
        String message;
        switch (result) {
            case TAKEN:
                message = "You take the " + name + ".";
                break;
            case NOT_FOUND:
                message = "There is no " + name + " here.";
                break;
            case TOO_HEAVY:
                message = "The " + name + " is too heavy. "
                        + "Your carrying limit is "
                        + player.getMaxWeightInGrams() + " g.";
                break;
            default:
                throw new IllegalStateException(
                        "Unexpected take result: " + result);
        }
        game.printLine(message);
        return false;
    }
}
