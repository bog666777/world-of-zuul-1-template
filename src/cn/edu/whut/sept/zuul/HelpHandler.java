package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code help} 命令，显示游戏提示和可用命令.
 *
 * <p>命令列表由当前游戏的注册表提供，新增命令后帮助信息会随之更新。
 *
 * @author 彭鸿伟
 * @version 1.3.0
 */
final class HelpHandler implements CommandHandler {

    /** 创建帮助命令处理器，显示帮助时再读取当前游戏的命令列表. */
    HelpHandler() {
    }

    /**
     * 说明任务目标、负重限制、存取进度和用户设置，再列出可用命令.
     *
     * @param command 帮助命令，忽略命令词之后的参数
     * @param game 负责显示帮助信息及可用命令列表的游戏实例
     * @return 始终返回 {@code false}，显示帮助后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        game.showGoal();
        game.printLine("The office is east of the computing lab.");
        game.printLine("");
        game.printLine("Use 'look' to search a room and 'items' "
                + "to check your load.");
        game.printLine("Use 'take <item> [count]' or "
                + "'drop <item> [count]'. The default count is one.");
        game.printLine("Carry the map and type 'map' to see routes.");
        game.printLine("Bring the key to the pub. 'open locker' "
                + "reveals a clue about the cookie.");
        game.printLine("Find the magic cookie to carry more. "
                + "Type 'take cookie', then 'eat cookie'.");
        game.printLine("");
        game.printLine("Type 'save' for the default slot or 'save <name>' "
                + "for a named slot.");
        game.printLine("Type 'saves' to list slots and save times in UTC.");
        game.printLine("Use a single word for the name. "
                + "Saving to the same slot replaces its contents.");
        game.printLine("");
        game.printLine("Type 'load' for the default slot or 'load <name>' "
                + "for a named slot.");
        game.printLine("Loading replaces unsaved progress. "
                + "Save first to keep it.");
        game.printLine("");
        game.printLine("Type 'name <player>' to set a one-word name "
                + "for this game and new games.");
        game.printLine("Type 'autolook on' or 'autolook off' to show "
                + "or hide room items after 'go', 'back' or 'load'.");
        game.printLine("Use 'settings' to check your current name, "
                + "default name and auto-look setting.");
        game.printLine("");
        game.printLine("Use 'register <account>' or 'login <account>'.");
        game.printLine("Enter the password on the next line. "
                + "Use 'logout' to return to guest mode.");
        game.printLine("Switching profiles starts at the gate. "
                + "Use 'continue' to resume that profile.");
        game.printLine("Changes auto-save on quit, end of input, "
                + "login or logout. Manual slots stay separate.");
        game.printLine("");
        game.printLine("Your command words are:");
        game.showCommands();
        return false;
    }
}
