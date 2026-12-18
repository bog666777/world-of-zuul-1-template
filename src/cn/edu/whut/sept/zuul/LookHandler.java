package cn.edu.whut.sept.zuul;

import java.util.List;

/**
 * 处理 {@code look} 命令，显示当前房间的位置、出口及物品信息.
 *
 * <p>查看房间不会移动玩家，也不会取走或重新排列房间内的物品。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class LookHandler implements CommandHandler {

    /** 创建查看房间的命令处理器. */
    LookHandler() {
    }

    /**
     * 显示当前房间的描述和出口，按放入顺序列出所有物品及其重量.
     *
     * @param command 查看命令，不接受额外参数
     * @param game 提供当前位置并负责输出的游戏实例
     * @return 始终返回 {@code false}，查看后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'look' without an argument.");
            return false;
        }

        Room room = game.getCurrentRoom();
        game.printLine(room.getLongDescription());
        List<Item> items = room.getItems();
        if (items.isEmpty()) {
            game.printLine("There are no items here.");
            return false;
        }

        game.printLine("Items:");
        for (Item item : items) {
            game.printLine("- " + item.getName() + " ("
                    + item.getWeightInGrams() + " g): "
                    + item.getDescription());
        }
        return false;
    }
}
