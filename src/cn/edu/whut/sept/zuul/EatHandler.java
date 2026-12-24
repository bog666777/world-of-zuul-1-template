package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code eat cookie} 命令，显示食用魔法饼干的结果.
 *
 * <p>玩家需要先用 {@code take cookie} 拾取饼干。
 * 只有成功食用背包中的魔法饼干后，负重上限才会提高。
 *
 * @author 彭鸿伟
 * @version 0.8.1-SNAPSHOT
 */
final class EatHandler implements CommandHandler {

    /** 创建食用魔法饼干的命令处理器. */
    EatHandler() {
    }

    /**
     * 检查物品名称，请求玩家食用饼干并显示结果.
     *
     * @param command 食用命令，只接受一个参数 {@code cookie}
     * @param game 提供当前玩家并负责输出的游戏实例
     * @return 始终返回 {@code false}，处理完命令后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            game.printLine("Eat what?");
            return false;
        }
        if (command.hasExtraWords()) {
            game.printLine("Type 'eat cookie'.");
            return false;
        }
        if (!Item.COOKIE_NAME.equals(command.getSecondWord())) {
            game.printLine("You can only eat a magic cookie.");
            return false;
        }

        Player player = game.getPlayer();
        Player.EatResult result = player.eatCookie();
        switch (result) {
            case EATEN:
                game.printLine("You eat the magic cookie. "
                        + "Your carrying limit is now "
                        + player.getMaxWeightInGrams() + " g.");
                break;
            case NOT_CARRIED:
                game.printLine("You are not carrying a magic cookie.");
                break;
            case LIMIT_REACHED:
                game.printLine("Your carrying limit cannot increase "
                        + "any further.");
                break;
            default:
                throw new IllegalStateException(
                        "Unexpected eat result: " + result);
        }
        return false;
    }
}
