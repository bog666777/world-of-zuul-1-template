package cn.edu.whut.sept.zuul;

import java.io.Console;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * World of Zuul 游戏的程序入口，负责创建并组装游戏运行所需的依赖对象.
 *
 * <p>程序启动时创建命令注册表和输入读取器，
 * 通过构造方法将注册表、输入读取器及输出流传入 {@link Game}。
 * 进入主循环前读取用户设置，数据库不存在时使用默认设置。
 *
 * @author 彭鸿伟
 * @version 1.1.0
 */
public final class Main {

    /** 工具类仅提供程序入口，无需创建实例. */
    private Main() {
    }

    /**
     * 检测真正连接终端的控制台，避免重定向时混用输入来源.
     *
     * <p>交互输入采用控制台字符集，文件和管道输入沿用 UTF-8。
     * 部分新版 JDK 在重定向输入时仍会提供控制台对象。
     *
     * @return 交互终端，重定向时为 null
     */
    private static Console terminalConsole() {
        // Windows 下部分 JDK 的行编辑器会回显口令，优先使用内置控制台。
        // 只影响当前 Java 进程，保留启动者显式指定的控制台实现。
        if (System.getProperty("os.name", "").startsWith("Windows")) {
            System.getProperties().putIfAbsent("jdk.console", "java.base");
        }
        Console console = System.console();
        if (console == null) {
            return null;
        }

        try {
            // JDK 17 没有 isTerminal 方法，通过反射兼容新旧版本。
            boolean terminal = (boolean) Console.class
                    .getMethod("isTerminal").invoke(console);
            return terminal ? console : null;
        } catch (NoSuchMethodException error) {
            // 旧版 JDK 仅在连接控制台时返回非空对象。
            return console;
        } catch (ReflectiveOperationException error) {
            return null;
        }
    }

    /**
     * 初始化游戏运行环境并启动游戏主循环.
     *
     * <p>按输入来源选择字符集，通过标准输出显示游戏信息。
     * 玩家主动退出、提交任务成功或输入结束时结束本局游戏。
     *
     * @param args 命令行参数，当前版本未使用
     */
    public static void main(final String[] args) {
        CommandWords commands = new CommandWords();

        // 在程序入口指定输入来源和字符集，供整个游戏过程复用。
        Console terminal = terminalConsole();
        Charset charset = terminal == null
                ? StandardCharsets.UTF_8 : terminal.charset();
        Scanner reader = new Scanner(System.in, charset);

        // 将运行环境提供的输入输出对象传入游戏。
        PrintStream output = terminal == null
                ? new PrintStream(System.out, true, StandardCharsets.UTF_8)
                : System.out;
        Game game = new Game(commands, reader, output);
        if (terminal != null) {
            game.usePasswordReader(() -> terminal.readPassword("Password: "));
        }
        game.loadSettings();
        game.play();
    }
}
