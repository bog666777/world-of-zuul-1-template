package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code take} 命令，根据玩家的拾取结果显示提示.
 *
 * @author 彭鸿伟
 * @version 1.0.0
 */
final class TakeHandler implements CommandHandler {

    /** 创建拾取命令处理器. */
    TakeHandler() {
    }

    /**
     * 检查物品名称，并请求玩家从当前房间拾取指定物品.
     *
     * @param command 拾取命令，接受物品名称和可选件数
     * @param game 提供当前玩家并显示拾取结果的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            game.printLine("Take what?");
            return false;
        }
        int count = command.getQuantity();
        if (count == 0) {
            game.printLine("Type 'take <item> [count]'.");
            return false;
        }

        Player player = game.getPlayer();
        String name = command.getSecondWord();
        Player.TakeResult result = player.takeItems(name, count);
        String message;
        switch (result) {
            case TAKEN:
                message = count == 1 ? "You take the " + name + "."
                    : "You take " + name + " x" + count + ".";
                break;
            case NOT_FOUND:
                message = count == 1 ? "There is no " + name + " here."
                    : "Not enough " + name + " here.";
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
