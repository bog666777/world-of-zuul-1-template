package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code settings} 命令，显示当前玩家姓名和用户设置.
 *
 * <p>读档后玩家姓名可能与新游戏的默认姓名不同，分别显示两者。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
final class SettingsHandler implements CommandHandler {

    /** 创建查看用户设置的命令处理器. */
    SettingsHandler() {
    }

    /**
     * 从当前游戏读取姓名和开关状态，查看设置时无需访问数据库.
     *
     * @param command 查看设置命令，不接受额外参数
     * @param game 提供玩家、用户设置及输出方法的游戏实例
     * @return 始终返回 {@code false}，查看后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord() || command.hasExtraWords()) {
            game.printLine("Type 'settings' without an argument.");
            return false;
        }
        if (game.getAccount() != null) {
            game.printLine("Account: " + game.getAccount());
        }
        UserSettings settings = game.getSettings();
        game.printLine("Current player: " + game.getPlayer().getName());
        game.printLine("Name for new games: " + settings.getPlayerName());
        game.printLine("Auto-look: "
                + (settings.isAutoLookEnabled() ? "on" : "off"));
        return false;
    }
}
