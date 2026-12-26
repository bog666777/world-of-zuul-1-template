package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code drop} 命令，将指定物品或全部随身物品放到当前房间.
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
final class DropHandler implements CommandHandler {

    /** 创建丢弃命令处理器. */
    DropHandler() {
    }

    /**
     * 检查丢弃命令的参数，交给玩家转移物品并显示结果.
     *
     * @param command 丢弃命令，接受物品名称和可选件数，或单独的 {@code all}
     * @param game 提供当前玩家并显示丢弃结果的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            game.printLine("Drop what?");
            return false;
        }
        String name = command.getSecondWord();
        int count = command.getQuantity();
        if (count == 0 || ("all".equals(name) && command.hasExtraWords())) {
            game.printLine("Type 'drop <item> [count]' or 'drop all'.");
            return false;
        }
        Player player = game.getPlayer();
        if ("all".equals(name)) {
            if (player.dropAllItems() == 0) {
                game.printLine("Your backpack is empty.");
            } else {
                game.printLine("You drop all your items.");
            }
        } else if (player.dropItems(name, count)) {
            game.printLine(count == 1 ? "You drop the " + name + "."
                    : "You drop " + name + " x" + count + ".");
        } else if (count > 1) {
            game.printLine("Not enough " + name + " in your backpack.");
        } else {
            game.printLine("You are not carrying the " + name + ".");
        }
        return false;
    }
}
