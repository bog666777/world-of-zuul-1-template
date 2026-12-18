package cn.edu.whut.sept.zuul;

import java.util.List;

/**
 * 处理 {@code items} 命令，分别显示当前房间和玩家背包中的物品及总重量.
 *
 * <p>按照物品放入房间或被玩家拾取的顺序逐件显示，同名物品分别列出。
 * 查看清单不会转移物品或改变玩家的位置。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class ItemsHandler implements CommandHandler {

    /** 创建查看物品清单的命令处理器. */
    ItemsHandler() {
    }

    /**
     * 显示房间和背包的物品清单、各自的总重量以及玩家的负重上限.
     *
     * @param command 查看物品清单的命令，不接受额外参数
     * @param game 提供当前房间和玩家并负责输出的游戏实例
     * @return 始终返回 {@code false}，查看后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'items' without an argument.");
            return false;
        }

        Room room = game.getCurrentRoom();
        Player player = game.getPlayer();

        game.printLine("Room items:");
        printItems(game, room.getItems(), "There are no items here.");
        game.printLine("Room total: " + room.getTotalItemWeightInGrams()
                + " g");

        game.printLine("Backpack items:");
        printItems(game, player.getItems(), "Your backpack is empty.");
        game.printLine("Backpack total: " + player.getCarriedWeightInGrams()
                + " g (limit: " + player.getMaxWeightInGrams() + " g)");
        return false;
    }

    /**
     * 按列表顺序输出每件物品的名称和重量，列表为空时显示相应提示.
     *
     * @param game 负责输出清单的游戏实例
     * @param items 房间或背包中的物品
     * @param emptyMessage 没有物品时显示的提示
     */
    private void printItems(final Game game, final List<Item> items,
                            final String emptyMessage) {
        if (items.isEmpty()) {
            game.printLine(emptyMessage);
            return;
        }

        for (Item item : items) {
            game.printLine("- " + item.getName() + " ("
                    + item.getWeightInGrams() + " g)");
        }
    }
}
