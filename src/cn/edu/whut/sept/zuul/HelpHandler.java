package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code help} 命令，显示游戏提示和可用命令.
 *
 * <p>命令列表由当前游戏的注册表提供，新增命令后帮助信息会随之更新。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class HelpHandler implements CommandHandler {

    /** 创建帮助命令处理器，显示帮助时再读取当前游戏的命令列表. */
    HelpHandler() {
    }

    /**
     * 先输出游戏提示，再按注册顺序列出可用命令.
     *
     * @param command 帮助命令，忽略命令词之后的参数
     * @param game 提供当前可用命令列表的游戏实例
     * @return 始终返回 {@code false}，显示帮助后继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        System.out.println("You are lost. You are alone. You wander");
        System.out.println("around at the university.");
        System.out.println();
        System.out.println("Your command words are:");
        game.showCommands();
        return false;
    }
}
