package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 对移动、帮助及退出命令处理器进行单元测试.
 *
 * <p>通过模拟房间移动结果及记录命令执行过程中的输出，
 * 分别验证各命令处理器的参数检查、执行结果及返回值。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class CommandHandlerTest {

    /** 测试使用的命令注册表. */
    private final CommandWords commands = new CommandWords();

    /** 为游戏实例提供的模拟输入读取器. */
    private final Scanner input = new Scanner("");

    /** 用于保存命令执行过程中产生的输出信息. */
    private final ByteArrayOutputStream buffer =
            new ByteArrayOutputStream();

    /** 将游戏输出写入内存的输出流. */
    private final PrintStream output =
            new PrintStream(buffer, true, StandardCharsets.UTF_8);

    /** 记录移动命令处理器请求的移动方向. */
    private final List<String> directions = new ArrayList<>();

    /** 测试用例预先设置的目标房间. */
    private Room destination;

    /**
     * 模拟房间移动过程，避免命令处理器测试依赖实际地图结构.
     */
    private final Game game = new Game(commands, input, output) {

        /**
         * 记录请求的移动方向并返回预先设置的目标房间.
         *
         * @param direction 请求的移动方向
         * @return 目标房间，移动失败时返回 {@code null}
         */
        @Override
        Room tryMove(final String direction) {
            directions.add(direction);
            return destination;
        }
    };

    /**
     * 获取命令执行过程中产生的输出信息.
     *
     * @return 统一换行格式并去除首尾空白后的输出内容
     */
    private String getOutput() {
        return buffer.toString(StandardCharsets.UTF_8)
                .replace("\r\n", "\n").strip();
    }

    /**
     * 在每个测试用例执行结束后关闭输入读取器及输出流.
     */
    @AfterEach
    void closeResources() {
        input.close();
        output.close();
    }

    /**
     * 验证移动成功后能够显示目标房间的信息并继续游戏.
     */
    @Test
    void testGoWithValidDirection() {
        destination = new Room("in a test room");
        destination.setExit("west", new Room("outside"));

        GoHandler handler = new GoHandler();
        Command command = new Command("go", "east");

        boolean finished = handler.execute(command, game);

        Assertions.assertFalse(finished);
        Assertions.assertEquals(List.of("east"), directions);
        Assertions.assertEquals(
                destination.getLongDescription(), getOutput());
    }

    /**
     * 验证缺少方向参数时能够提示玩家且不执行移动操作.
     */
    @Test
    void testGoWithoutDirection() {
        GoHandler handler = new GoHandler();
        Command command = new Command("go", null);

        boolean finished = handler.execute(command, game);

        Assertions.assertFalse(finished);
        Assertions.assertTrue(directions.isEmpty());
        Assertions.assertEquals("Go where?", getOutput());
    }

    /**
     * 验证指定方向不存在出口时能够提示玩家并继续游戏.
     */
    @Test
    void testGoWithInvalidDirection() {
        destination = null;

        GoHandler handler = new GoHandler();
        Command command = new Command("go", "north");

        boolean finished = handler.execute(command, game);

        Assertions.assertFalse(finished);
        Assertions.assertEquals(List.of("north"), directions);
        Assertions.assertEquals("There is no door!", getOutput());
    }

    /**
     * 验证帮助命令能够显示游戏提示及已注册的命令列表.
     */
    @Test
    void testHelpCommand() {
        HelpHandler handler = new HelpHandler();
        Command command = new Command("help", null);

        boolean finished = handler.execute(command, game);

        String result = getOutput();
        String expected = "Your command words are:\n"
                + commands.getCommandList().strip();

        Assertions.assertFalse(finished);
        Assertions.assertTrue(result.contains("You are lost."));
        Assertions.assertTrue(result.endsWith(expected));
        Assertions.assertTrue(directions.isEmpty());
    }

    /**
     * 验证不带参数的退出命令能够正确结束游戏.
     */
    @Test
    void testQuitWithoutArgument() {
        QuitHandler handler = new QuitHandler();
        Command command = new Command("quit", null);

        boolean finished = handler.execute(command, game);

        Assertions.assertTrue(finished);
        Assertions.assertTrue(getOutput().isEmpty());
    }

    /**
     * 验证退出命令携带多余参数时能够拒绝退出并提示玩家.
     */
    @Test
    void testQuitWithArgument() {
        QuitHandler handler = new QuitHandler();
        Command command = new Command("quit", "now");

        boolean finished = handler.execute(command, game);

        Assertions.assertFalse(finished);
        Assertions.assertEquals("Quit what?", getOutput());
    }
}
