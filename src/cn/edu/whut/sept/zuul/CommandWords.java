package cn.edu.whut.sept.zuul;

/**
 * 维护游戏支持的命令词，供 {@link Parser} 校验输入和显示帮助信息.
 *
 * <p>命令识别和帮助列表使用同一份词表。命令词匹配后，
 * 相应参数的含义及有效性由 {@link Game} 在执行命令时判断。
 *
 * @author 彭鸿伟
 * @version 0.1.0
 */
public class CommandWords {
    /** 按帮助信息的显示顺序保存命令词，所有实例共享此数组. */
    private static final String[] VALID_COMMANDS = {
            "go", "quit", "help"
    };

    /** 创建供解析器使用的命令词管理对象. */
    public CommandWords() {
        // 命令词表由所有实例共享，无需在此重复创建。
    }

    /**
     * 检查输入是否与词表中的某个命令词完全匹配，比较时区分大小写.
     *
     * @param aString 待检查的命令词，空白行对应 {@code null}
     * @return 找到匹配项时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isCommand(final String aString) {
        for (int i = 0; i < VALID_COMMANDS.length; i++) {
            // aString 可能为 null，因此由词表中的命令词调用 equals。
            if (VALID_COMMANDS[i].equals(aString)) {
                return true;
            }
        }
        return false;
    }

    /** 按照命令词表中的顺序输出所有可用命令. */
    public void showAll() {
        for (String command: VALID_COMMANDS) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
