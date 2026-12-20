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
 * 依次指定随机选择的结果，检查魔法饼干的放置、传送目标及重访房间时的物品状态。
 *
 * @author 彭鸿伟
 * @version 0.6.0-SNAPSHOT
 */
final class GameTest {

    /** 放置饼干和传送各有四个候选房间，两组房间的范围不同. */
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
     * @param indices 第一个索引用于放置魔法饼干，后续索引依次用于每次传送
     * @return 已完成地图初始化的游戏实例
     */
    private Game createGame(final int... indices) {
        Random random = new Random(0) {
            /** 下次选择时要读取的索引在序列中的位置. */
            private int position;

            /**
             * 核对候选范围并返回本次测试指定的索引.
             *
             * @param bound 候选房间数量
             * @return 当前用例指定的房间索引
             */
            @Override
            public int nextInt(final int bound) {
                Assertions.assertEquals(ROOM_COUNT, bound);
                Assertions.assertTrue(position < indices.length,
                        "出现了额外的随机选择");
                int selected = indices[position];
                position++;
                return selected;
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

    /** 逐一验证从办公室向东进入传送房间后能够到达四个普通房间. */
    @Test
    void testTeleportDestinations() {
        for (int index = 0; index < ROOM_COUNT; index++) {
            Game session = createGame(0, index);
            Room start = session.getCurrentRoom();
            Room lab = session.tryMove("south");
            Assertions.assertNotNull(lab);
            Room office = session.tryMove("east");
            Assertions.assertNotNull(office);
            Assertions.assertSame(lab, office.getExit("west"));
            Assertions.assertInstanceOf(TeleportRoom.class,
                    office.getExit("east"));

            List<Room> targets = List.of(start, start.getExit("east"),
                    start.getExit("west"), lab);
            Assertions.assertSame(targets.get(index), session.tryMove("east"));
            Assertions.assertSame(targets.get(index), session.getCurrentRoom());
        }
    }

    /** 验证回退后再次进入会重新选择目标，重访讲堂时已拾取的教材不会再出现. */
    @Test
    void testRepeatedTeleportKeepsRoomChanges() {
        // 首次选择用于放置饼干，之后三次传送依次到达讲堂、酒吧和讲堂。
        Game session = createGame(0, 1, 2, 1);
        Room start = session.getCurrentRoom();
        Room theater = start.getExit("east");
        Room pub = start.getExit("west");
        Player player = session.getPlayer();
        session.tryMove("south");
        Room office = session.tryMove("east");
        Assertions.assertNotNull(office);

        Assertions.assertSame(theater, session.tryMove("east"));
        Item book = theater.findItem("book");
        Assertions.assertNotNull(book);
        Assertions.assertEquals(Player.TakeResult.TAKEN,
                player.takeItem("book"));
        Assertions.assertSame(office, player.tryGoBack());
        Assertions.assertSame(pub, session.tryMove("east"));
        Assertions.assertSame(office, player.tryGoBack());
        Assertions.assertSame(theater, session.tryMove("east"));
        Assertions.assertNull(theater.findItem("book"));
        Assertions.assertEquals(List.of(book), player.getItems());
    }
}
