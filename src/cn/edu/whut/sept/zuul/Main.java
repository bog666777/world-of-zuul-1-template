package cn.edu.whut.sept.zuul;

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
 * @version 0.8.0-SNAPSHOT
 */
public final class Main {

    /** 工具类仅提供程序入口，无需创建实例. */
    private Main() {
    }

    /**
     * 初始化游戏运行环境并启动游戏主循环.
     *
     * <p>使用 UTF-8 字符集读取玩家输入，通过标准输出显示游戏信息。
     *
     * @param args 命令行参数，当前版本未使用
     * @throws java.util.NoSuchElementException 如果游戏退出前输入已结束
     */
    public static void main(final String[] args) {
        CommandWords commands = new CommandWords();

        // 在程序入口指定输入来源和字符集，供整个游戏过程复用。
        Scanner reader = new Scanner(
                System.in, StandardCharsets.UTF_8);

        // 将运行环境提供的输入输出对象传入游戏。
        Game game = new Game(commands, reader, System.out);
        game.loadSettings();
        game.play();
    }
}
