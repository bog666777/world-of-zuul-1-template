package cn.edu.whut.sept.zuul;

/**
 * 用钥匙打开酒吧储物柜并查看魔法饼干的实时线索.
 *
 * @author 彭鸿伟
 * @version 1.1.0-SNAPSHOT
 */
final class OpenHandler implements CommandHandler {

    /** 创建命令处理器. */
    OpenHandler() {
    }

    /**
     * 用钥匙打开酒吧储物柜并查看魔法饼干的实时线索.
     *
     * @param command 玩家输入的命令
     * @param game 当前游戏
     * @return 始终返回 false，继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        Campus campus = game.getCampus();
        Player player = game.getPlayer();
        if (!"locker".equals(command.getSecondWord())
                || command.hasExtraWords()) {
            game.printLine("Type 'open locker'.");
        } else if (game.getCurrentRoom() != campus.getRoom("pub")) {
            game.printLine("The locker is in the campus pub.");
        } else if (!campus.isLockerOpen()
                && !player.getItems().contains(campus.getItem("brass_key"))) {
            game.printLine("The locker is locked. Find the brass key.");
        } else {
            if (!campus.isLockerOpen()) {
                campus.setLockerOpen(true);
                game.printLine("The key turns. The locker clicks open. "
                        + "A compass needle spins, then settles.");
            }
            game.printLine("A charmed compass reads: "
                    + locateCookie(campus, player));
        }
        return false;
    }

    /**
     * 按本局物品的实际位置生成提示，拾取、丢弃或食用后再次查看仍准确.
     *
     * @param campus 本局地图
     * @param player 当前玩家
     * @return 饼干所在位置或食用状态
     */
    private String locateCookie(final Campus campus, final Player player) {
        Item cookie = campus.getItem("magic_cookie");
        if (player.getItems().contains(cookie)) {
            return "The cookie is in your backpack.";
        }
        for (String id : campus.getRoomIds()) {
            Room room = campus.getRoom(id);
            if (room.getItems().contains(cookie)) {
                return "The cookie is " + room.getShortDescription() + ".";
            }
        }
        return "The cookie has been eaten.";
    }
}
