package cn.edu.whut.sept.zuul;

import java.sql.SQLException;
import java.util.Arrays;

/**
 * 处理本地账号的注册、登录和退出.
 *
 * @author 彭鸿伟
 * @version 1.2.0-SNAPSHOT
 */
final class AccountHandler implements CommandHandler {

    /** 创建命令处理器. */
    AccountHandler() {
    }

    /**
     * 处理本地账号的注册、登录和退出.
     *
     * @param command 玩家输入的命令
     * @param game 当前游戏
     * @return 始终返回 false，继续游戏
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        try {
            if ("logout".equals(command.getCommandWord())) {
                logout(command, game);
            } else if (game.getAccount() != null) {
                game.printLine("Type 'logout' before switching accounts.");
            } else if (!command.hasValidNameArgument()
                    || !AccountStore.accepts(command.getSecondWord())) {
                game.printLine("Type '" + command.getCommandWord()
                        + " <account>'. Use 1-32 letters, digits, _ or -."
                        + " The name guest is reserved.");
            } else {
                identify(command, game);
            }
        } catch (SQLException error) {
            game.printLine("Account unavailable. Current game unchanged.");
        }
        return false;
    }

    /**
     * 单独读取一行口令，不保存到命令对象，用完后清空字符数组.
     *
     * @param command 注册或登录命令
     * @param game 当前游戏
     * @throws SQLException 如果无法核对身份或打开账号数据库
     */
    private void identify(final Command command, final Game game)
            throws SQLException {
        String user = command.getSecondWord();
        char[] secret = game.readPassword();
        if (secret == null) {
            game.printLine("Account operation cancelled.");
            return;
        }
        try {
            if (!AccountStore.validPassword(secret)) {
                game.printLine("Use a nonblank password of 8-128 characters.");
            } else if ("register".equals(command.getCommandWord())) {
                if (game.register(user, secret)) {
                    game.printLine("Registered. You're still a guest. "
                            + "Type 'login " + user + "'.");
                } else {
                    game.printLine("Account already exists. "
                            + "Try logging in instead.");
                }
            } else if (game.login(user, secret)) {
                game.printLine("Logged in as " + user + ".");
                game.showArrival(game.getCurrentRoom());
            } else {
                game.printLine("Account or password incorrect.");
            }
        } finally {
            Arrays.fill(secret, '\0');
        }
    }

    /**
     * 仅允许已登录玩家执行无参数的退出命令.
     *
     * @param command 退出命令
     * @param game 当前游戏
     * @throws SQLException 如果无法切换回游客数据库
     */
    private void logout(final Command command, final Game game)
            throws SQLException {
        if (command.hasSecondWord()) {
            game.printLine("Type 'logout' without an argument.");
        } else if (game.getAccount() == null) {
            game.printLine("Already playing as a guest.");
        } else {
            game.logout();
            game.printLine("Logged out. Playing as a guest.");
            game.showArrival(game.getCurrentRoom());
        }
    }
}
