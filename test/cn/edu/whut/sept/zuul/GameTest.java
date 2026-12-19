package cn.edu.whut.sept.zuul;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 对 {@link Game} 类的房间移动及地图初始化功能进行单元测试.
 *
 * <p>通过调用 {@link Game#tryMove(String)} 方法，
 * 验证移动成功、移动失败及回退后的玩家位置和物品状态。
 * 指定随机选取的房间，检查魔法饼干的初始位置和拾取后的状态。
 *
 * @author 彭鸿伟
 * @version 0.5.0-SNAPSHOT
 */
final class GameTest {

    /** 正门以外可放置饼干的房间数. */
    private static final int ROOM_COUNT = 4;

    /** 为游戏实例提供的模拟输入读取器. */
    private final Scanner input = new Scanner("");

    /** 用于隔离实际控制台输出的测试输出流. */
    private final PrintStream output = new PrintStream(
            OutputStream.nullOutputStream(),
            true, StandardCharsets.UTF_8);

    /** 用于验证房间移动及玩家位置变化的游戏实例. */
    private final Game game;

    /** 为每个用例创建独立的校园地图和玩家. */
    GameTest() {
        game = new Game(new CommandWords(), input, output);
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

    /** 验证回退只改变位置，拾取的物品仍在背包中且不会重新出现在原房间. */
    @Test
    void testBackKeepsCarriedItem() {
        Room start = game.getCurrentRoom();
        Player player = game.getPlayer();
        Room lab = game.tryMove("south");
        Assertions.assertNotNull(lab);
        Item report = lab.findItem("report");
        Assertions.assertNotNull(report);
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                player.takeItem("report"));

        Assertions.assertSame(start, player.tryGoBack());
        Assertions.assertSame(start, game.getCurrentRoom());
        Assertions.assertEquals(List.of(report), player.getItems());
        Assertions.assertEquals(report.getWeightInGrams(),
                player.getCarriedWeightInGrams());
        Assertions.assertSame(lab, game.tryMove("south"));
        Assertions.assertNull(lab.findItem("report"));
    }

    /**
     * 指定随机选择的房间索引，创建只用于检查地图及移动的游戏.
     *
     * @param index 本次放置魔法饼干的候选房间索引
     * @return 已完成地图初始化的游戏实例
     */
    private Game createGame(final int index) {
        Random random = new Random(0) {
            /**
             * 核对候选范围并返回本次测试指定的索引.
             *
             * @param bound 候选房间数量
             * @return 当前用例指定的房间索引
             */
            @Override
            public int nextInt(final int bound) {
                Assertions.assertEquals(ROOM_COUNT, bound);
                return index;
            }
        };
        return new Game(new CommandWords(), input, output, random);
    }

    /** 逐个指定四个候选房间，验证每局只有目标房间放置了一块饼干. */
    @Test
    void testCookiePlacement() {
        for (int index = 0; index < ROOM_COUNT; index++) {
            Room start = createGame(index).getCurrentRoom();
            Room lab = start.getExit("south");
            List<Room> rooms = List.of(start.getExit("east"),
                    start.getExit("west"), lab, lab.getExit("east"));
            Assertions.assertNull(start.findItem("cookie"));

            for (int i = 0; i < rooms.size(); i++) {
                long count = rooms.get(i).getItems().stream()
                        .filter(Item::isMagicCookie).count();
                Assertions.assertEquals(i == index ? 1L : 0L, count);
            }
        }
    }

    /** 验证拾取饼干后再次进入讲堂不会生成第二块饼干. */
    @Test
    void testCookieDoesNotRespawn() {
        Game session = createGame(0);
        Room theater = session.tryMove("east");
        Item placed = theater.findItem("cookie");
        Assertions.assertNotNull(placed);
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                session.getPlayer().takeItem("cookie"));

        session.tryMove("west");
        Assertions.assertSame(theater, session.tryMove("east"));
        Assertions.assertNull(theater.findItem("cookie"));
        Assertions.assertEquals(List.of(placed),
                session.getPlayer().getItems());
    }
}
