package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 从指定的输入读取器中读取一行文本，并将其解析为 {@link Command} 对象.
 *
 * <p>解析器按空白字符分隔单词，只使用前两个单词。
 * 第一个单词交给 {@link CommandWords} 检查，
 * 第二个单词由具体的命令处理器解释。
 *
 * <p>例如，输入 {@code go east} 时，解析器识别命令词 {@code go}，
 * 并将方向 {@code east} 保存在命令对象中。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
public class Parser {
    /** 用于识别合法命令词的命令注册表. */
    private final CommandWords commands;

    /** 由调用方提供，在多轮命令解析过程中复用的输入读取器. */
    private final Scanner reader;

    /**
     * 使用指定的命令注册表和输入读取器创建解析器.
     *
     * <p>游戏运行时可以传入连接到控制台的读取器，
     * 测试时也可以传入包含预设命令的读取器。
     * 读取器的生命周期由调用方管理。
     *
     * @param registry 用于识别命令词的注册表
     * @param input 提供待解析命令的输入读取器
     */
    public Parser(final CommandWords registry,
                  final Scanner input) {
        commands = registry;
        reader = input;
    }

    /**
     * 读取一整行输入并解析为游戏命令.
     *
     * <p>空白行和无法识别的命令都产生未知命令对象。
     * 即使第一个单词未被识别，解析器仍会保留输入中的第二个单词。
     * 第三个及以后的单词被忽略。
     *
     * @return 本次输入对应的命令对象，未知命令的命令词为 {@code null}
     * @throws java.util.NoSuchElementException 如果输入已结束且没有下一行
     * @throws IllegalStateException 如果输入读取器已关闭
     */
    public Command getCommand() {
        String word1 = null;
        String word2 = null;

        String inputLine = reader.nextLine();

        // 只在当前行中取词，避免将下一行的命令误读为当前命令的参数。
        try (Scanner tokenizer = new Scanner(inputLine)) {
            if (tokenizer.hasNext()) {
                word1 = tokenizer.next();

                if (tokenizer.hasNext()) {
                    word2 = tokenizer.next();
                }
            }
        }

        // 未注册的命令词统一使用 null 表示，同时保留可能存在的参数。
        if (commands.isCommand(word1)) {
            return new Command(word1, word2);
        }

        return new Command(null, word2);
    }
}
