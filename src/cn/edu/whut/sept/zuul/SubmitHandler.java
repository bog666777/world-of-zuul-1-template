package cn.edu.whut.sept.zuul;

/**
 * 处理 {@code submit} 命令，在玩家主动提交任务时检查胜利条件.
 *
 * <p>提交成功后显示胜利信息并结束游戏。提交失败时说明原因，
 * 玩家可以继续探索、拾取物品并再次尝试。
 *
 * @author 彭鸿伟
 * @version 1.1.0
 */
final class SubmitHandler implements CommandHandler {

    /** 创建提交命令处理器，执行命令时再检查本局游戏的胜利条件. */
    SubmitHandler() {
    }

    /**
     * 检查命令参数，根据玩家所在的位置及随身物品显示提交结果.
     *
     * @param command 提交命令，不接受额外参数
     * @param game 提供胜利条件检查结果并显示提示的游戏实例
     * @return 仅在提交成功时返回 {@code true}，其余情况返回 {@code false}
     */
    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'submit' without an argument.");
            return false;
        }

        WinCondition.Result result = game.checkWinCondition();
        switch (result) {
            case WRONG_ROOM:
                game.printLine("You can only submit in the "
                        + "computing admin office.");
                break;
            case MISSING_BOTH:
                game.printLine("You need both the book and the report "
                        + "in your backpack.");
                break;
            case MISSING_BOOK:
                game.printLine("You still need the book.");
                break;
            case MISSING_REPORT:
                game.printLine("You still need the report.");
                break;
            case READY:
                game.printLine("The clerk stamps your report "
                        + "just as the bell rings.");
                game.printLine("You submit the book and the report. You win!");
                return true;
            default:
                throw new IllegalStateException(
                        "Unexpected submission result: " + result);
        }
        return false;
    }
}
