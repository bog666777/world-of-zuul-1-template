package cn.edu.whut.sept.zuul;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 对 {@link Game} 类的房间移动及玩家位置维护功能进行单元测试.
 *
 * <p>通过调用 {@link Game#tryMove(String)} 方法，
 * 验证移动成功及移动失败时玩家所在房间的变化情况。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
final class GameTest {

    /** 为游戏实例提供的模拟输入读取器. */
    private final Scanner input = new Scanner("");

    /** 用于隔离实际控制台输出的测试输出流. */
    private final PrintStream output = new PrintStream(
            OutputStream.nullOutputStream(),
            true, StandardCharsets.UTF_8);

    /** 用于验证房间移动及玩家位置变化的游戏实例. */
    private final Game game =
            new Game(new CommandWords(), input, output);

    /**
     * 在每个测试用例执行结束后关闭输入读取器及输出流.
     */
    @AfterEach
    void closeResources() {
        input.close();
        output.close();
    }

    /**
     * 验证成功移动后玩家所在的位置能够正确更新.
     */
    @Test
    void testSuccessfulMoveUpdatesCurrentRoom() {
        Room theater = game.tryMove("east");

        Assertions.assertNotNull(theater);
        Assertions.assertEquals(
                "in a lecture theater", theater.getShortDescription());

        // 从教室向西移动，应返回大学正门外。
        Room outside = theater.getExit("west");

        Assertions.assertNotNull(outside);
        Assertions.assertSame(outside, game.tryMove("west"));
    }

    /**
     * 验证移动失败后玩家仍然位于原来的房间.
     */
    @Test
    void testFailedMoveKeepsCurrentRoom() {
        Room lab = game.tryMove("south");

        Assertions.assertNotNull(lab);

        Room office = lab.getExit("east");

        Assertions.assertNotNull(office);

        // 实验室不存在南侧出口，移动失败后应保留当前位置。
        Assertions.assertNull(game.tryMove("south"));

        // 再向东移动，应当能够进入实验室东侧的办公室。
        Assertions.assertSame(office, game.tryMove("east"));
    }
}
