package cn.edu.whut.sept.zuul;

/**
 * 携带校园地图时显示路线、传送入口和当前位置.
 *
 * @author 彭鸿伟
 * @version 1.1.0-SNAPSHOT
 */
final class MapHandler implements CommandHandler {

    /** 创建命令处理器. */
    MapHandler() {
    }

    /**
     * 携带校园地图时显示路线、传送入口和当前位置.
     *
     * @param command 玩家输入的命令
     * @param game 当前游戏
     * @return 始终返回 false，继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'map' without an argument.");
        } else if (!game.getPlayer().getItems().contains(
                game.getCampus().getItem("campus_map"))) {
            game.printLine("Carry the map first. Try 'take map'.");
        } else {
            game.printLine("Campus map  (north is up)");
            game.printLine("[pub]---[outside]---[theater]");
            game.printLine("            |");
            game.printLine("          [lab]---[office]--->[portal]");
            game.printLine("The portal sends you to a random location.");
            game.printLine("You are here: "
                    + game.getCampus().getRoomId(game.getCurrentRoom()));
        }
        return false;
    }
}
