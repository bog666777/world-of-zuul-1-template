package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 读取玩家输入，将一行文本解析为一个 {@link Command} 对象。
 *
 * <p>解析器按空白字符分隔单词，只使用前两个单词。第一个单词交给
 * {@link CommandWords} 检查，第二个单词留给具体命令解释。
 * 例如，输入 {@code go east} 时，解析器识别 {@code go}，由游戏判断东侧是否有出口。
 *
 * @author 彭鸿伟
 * @version 0.1.0
 */
public class Parser
{
    /** 用于校验命令词和输出帮助列表的词表。 */
    private CommandWords commands;

    /** 在各轮命令之间复用的标准输入读取器。 */
    private Scanner reader;

    /** 创建命令词表，并将输入读取器连接到标准输入。 */
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }

    /**
     * 显示输入提示符，读取一整行并解析为游戏命令。
     *
     * <p>空白行和无法识别的命令都产生未知命令对象。即使第一个单词未被识别，
     * 解析器仍会保留输入中的第二个单词。第三个及以后的单词被忽略。
     *
     * @return 本次输入对应的命令对象，命令未知时其命令词为 {@code null}
     * @throws java.util.NoSuchElementException 如果标准输入已结束且没有下一行
     */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        System.out.print("> ");

        inputLine = reader.nextLine();

        // 只在本行内取词，避免把下一行的命令误读为当前命令的参数。
        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            word1 = tokenizer.next();   
            if(tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        if(commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            return new Command(null, word2);
        }
    }

    /** 在标准输出中列出当前词表支持的所有命令，供帮助信息使用。 */
    public void showCommands()
    {
        commands.showAll();
    }
}
