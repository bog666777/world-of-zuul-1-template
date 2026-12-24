package cn.edu.whut.sept.zuul;

import java.io.Console;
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
 * @version 0.8.1-SNAPSHOT
 */
public final class Main {

    /** 工具类仅提供程序入口，无需创建实例. */
    private Main() {
    }

    /**
     * 选择标准输入的字符集，避免中文姓名和存档名被错误解码.
     *
     * <p>交互输入采用控制台字符集，文件和管道输入沿用 UTF-8。
     * 部分新版 JDK 在重定向输入时仍会提供控制台对象。
     *
     * @return 本次游戏读取命令时使用的字符集
     */
    private static Charset inputCharset() {
        Console console = System.console();
        if (console == null) {
            return StandardCharsets.UTF_8;
        }

        try {
            // JDK 17 没有 isTerminal 方法，通过反射兼容新旧版本。
            boolean terminal = (boolean) Console.class
                    .getMethod("isTerminal").invoke(console);
            return terminal ? console.charset() : StandardCharsets.UTF_8;
        } catch (NoSuchMethodException error) {
            // 旧版 JDK 仅在连接控制台时返回非空对象。
            return console.charset();
        } catch (ReflectiveOperationException error) {
            return StandardCharsets.UTF_8;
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
        Scanner reader = new Scanner(System.in, inputCharset());

        // 将运行环境提供的输入输出对象传入游戏。
        Game game = new Game(commands, reader, System.out);
        game.loadSettings();
        game.play();
    }
}
