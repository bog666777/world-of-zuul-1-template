package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link LookHandler} 显示的房间信息、物品列表及参数提示.
 *
 * <p>为每个用例提供独立的房间，通过内存输出流读取命令的执行结果。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class LookHandlerTest {

    /** 查看命令的处理器. */
    private final LookHandler handler = new LookHandler();

    /** 为测试提供的房间，不依赖校园地图中预置的物品. */
    private final Room room;

    /** 本组测试直接调用处理器，无需读取控制台输入. */
    private final Scanner input = new Scanner("");

    /** 保存查看命令产生的输出. */
    private final ByteArrayOutputStream buffer =
            new ByteArrayOutputStream();

    /** 使用 UTF-8 编码写入内存的输出流. */
    private final PrintStream output =
            new PrintStream(buffer, true, StandardCharsets.UTF_8);

    /** 为处理器提供测试用例指定的房间. */
    private final Game game;

    /** 为当前用例创建空的阅览室及使用该房间的游戏实例. */
    LookHandlerTest() {
        room = new Room("in a reading room");
        game = new Game(new CommandWords(), input, output) {
            /**
             * 返回当前用例的测试房间.
             *
             * @return 当前用例布置的房间
             */
            @Override
            Room getCurrentRoom() {
                return room;
            }
        };
    }

    /** 在每个用例结束时关闭输入读取器和输出流. */
    @AfterEach
    void closeResources() {
        input.close();
        output.close();
    }

    /**
     * 读取查看命令产生的文本，统一不同系统的换行格式.
     *
     * @return 去掉末尾换行的命令输出
     */
    private String getOutput() {
        return buffer.toString(StandardCharsets.UTF_8)
                .replace("\r\n", "\n").stripTrailing();
    }

    /** 验证查看命令列出位置、出口和每件物品，且不改变房间内的物品. */
    @Test
    void testLookWithItems() {
        room.setExit("east", new Room("outside"));
        Item note = new Item("note", "A paper note.", 1);
        Item pen = new Item("pen", "A blue pen.", 2);
        room.addItem(note);
        room.addItem(pen);

        boolean finished = handler.execute(new Command("look", null), game);

        String expected = "You are in a reading room.\nExits: east\n"
                + "Items:\n- note (1 g): A paper note.\n"
                + "- pen (2 g): A blue pen.";
        Assertions.assertFalse(finished);
        Assertions.assertEquals(expected, getOutput());
        Assertions.assertEquals(List.of(note, pen), room.getItems());
    }

    /** 验证空房间仍显示位置和出口，并明确提示没有物品. */
    @Test
    void testLookInEmptyRoom() {
        boolean finished = handler.execute(new Command("look", null), game);

        String expected = "You are in a reading room.\nExits:\n"
                + "There are no items here.";
        Assertions.assertFalse(finished);
        Assertions.assertEquals(expected, getOutput());
    }

    /** 验证查看命令带有多余参数时提示正确用法并继续游戏. */
    @Test
    void testLookWithArgument() {
        boolean finished = handler.execute(new Command("look", "map"), game);

        Assertions.assertFalse(finished);
        Assertions.assertEquals(
                "Type 'look' without an argument.", getOutput());
    }
}
