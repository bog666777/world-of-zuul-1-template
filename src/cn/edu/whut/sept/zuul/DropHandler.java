package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code drop} 命令，将指定物品或全部随身物品放到当前房间.
 *
 * @author 彭鸿伟
 * @version 0.8.1-SNAPSHOT
 */
final class DropHandler implements CommandHandler {

    /** 创建丢弃命令处理器. */
    DropHandler() {
    }

    /**
     * 检查丢弃命令的参数，交给玩家转移物品并显示结果.
     *
     * @param command 丢弃命令，只接受一个物品名称或 {@code all}
     * @param game 提供当前玩家并显示丢弃结果的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            game.printLine("Drop what?");
            return false;
        }
        if (command.hasExtraWords()) {
            game.printLine("Type 'drop <item>' or 'drop all'.");
            return false;
        }

        Player player = game.getPlayer();
        String name = command.getSecondWord();
        if ("all".equals(name)) {
            if (player.dropAllItems() == 0) {
                game.printLine("Your backpack is empty.");
            } else {
                game.printLine("You drop all your items.");
            }
        } else if (player.dropItem(name)) {
            game.printLine("You drop the " + name + ".");
        } else {
            game.printLine("You are not carrying the " + name + ".");
        }
        return false;
    }
}
