package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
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
 * 对 {@link Game} 类的地图初始化、房间移动及游戏结束流程进行单元测试.
 *
 * <p>通过调用 {@link Game#tryMove(String)} 方法，
 * 验证移动成功、移动失败及回退后的玩家位置和物品状态。
 * 依次指定随机选择的结果，检查魔法饼干的放置、传送目标及重访房间时的物品状态。
 *
 * <p>通过 {@link Game#play()} 读取模拟输入，验证提交失败后能继续游戏，
 * 区分成功提交、主动退出和输入结束，使用临时数据库验证读档后仍能通关。
 *
 * @author 彭鸿伟
 * @version 1.3.0
 */
final class GameTest extends DatabaseTestSupport {

    /** 放置饼干和传送各有四个候选房间，两组房间的范围不同. */
    private static final int ROOM_COUNT = 4;

    /** 饼干位于讲堂时，提升负重上限、收集两件任务物品并抵达办公室的路线. */
    private static final String TO_OFFICE = String.join("\n",
            "go east", "take cookie", "eat cookie", "take book",
            "back", "go south", "take report", "go east");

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
        return new Game(new CommandWords(), input, output,
                controlledRandom(indices));
    }

    /**
     * 让地图测试和完整游戏流程使用相同的随机选择规则.
     *
     * @param indices 依次指定放置饼干及每次传送的目标索引
     * @return 依次返回指定索引的随机数生成器
     */
    private Random controlledRandom(final int... indices) {
        return new Random(0) {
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

    /**
     * 运行一局游戏，核对结束时的任务状态，并确认没有读取结束后的命令.
     *
     * @param expected 游戏结束时应得到的胜利条件检查结果
     * @param actions 依次输入的命令，最后一条应当结束游戏
     * @return 统一换行格式后的完整输出
     */
    private String playUntilEnd(final WinCondition.Result expected,
                                final String... actions) {
        String script = String.join("\n", actions) + "\nlook\n";
        try (Scanner reader = new Scanner(script)) {
            String log = playSession(reader, expected);
            Assertions.assertTrue(reader.hasNextLine());
            Assertions.assertEquals("look", reader.nextLine());
            return log;
        }
    }

    /**
     * 运行一局游戏，保留输入读取器供调用方检查未消费的内容.
     *
     * @param reader 本局的模拟输入
     * @param expected 游戏结束时的任务状态
     * @return 统一换行格式后的完整输出
     */
    private String playSession(final Scanner reader,
                               final WinCondition.Result expected) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream stream = new PrintStream(
                buffer, true, StandardCharsets.UTF_8)) {
            // 将饼干放在讲堂，若进入传送房间则传送回讲堂。
            Game session = new Game(new CommandWords(), reader, stream,
                    controlledRandom(0, 1), getDatabase());
            session.loadSettings();
            session.play();

            Assertions.assertEquals(expected, session.checkWinCondition());
        }
        return buffer.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    /**
     * 让游戏在输入耗尽时结束，检查没有触发主动退出或胜利提示.
     *
     * @param script 不含退出命令的输入
     * @return 本局的控制台输出
     */
    private String playToEndOfInput(final String script) {
        try (Scanner reader = new Scanner(script)) {
            String log = playSession(reader, WinCondition.Result.WRONG_ROOM);
            Assertions.assertFalse(reader.hasNextLine());
            Assertions.assertFalse(log.contains("Good bye."));
            Assertions.assertFalse(log.contains("You win!"));
            return log;
        }
    }

    /** 验证首次显示提示符时输入已结束，游戏正常返回且没有误报未知命令. */
    @Test
    void testEmptyInputEndsGame() {
        String log = playToEndOfInput("");
        Assertions.assertTrue(log.endsWith("> \n"));
        Assertions.assertFalse(log.contains("I don't know what you mean"));
    }

    /** 验证空行仍按未知命令处理，再次等待输入时才结束游戏. */
    @Test
    void testEndOfInputAfterBlankLine() {
        String log = playToEndOfInput("\n");
        Assertions.assertTrue(log.endsWith(
                "> I don't know what you mean...\n> \n"));
    }

    /** 验证末行没有换行符时仍能保存游戏，下次启动后能读回背包中的钥匙. */
    @Test
    void testEndOfInputAfterSave() {
        String log = playToEndOfInput("take key\nsave end");
        Assertions.assertTrue(log.contains("Game saved to slot 'end'."));
        String next = playUntilEnd(WinCondition.Result.WRONG_ROOM,
                "load end", "items", "quit");
        Assertions.assertTrue(next.contains("Game loaded from slot 'end'."));
        Assertions.assertTrue(next.contains("Backpack items:\n- key (35 g)\n"
                + "Backpack total: 35 g (limit: 700 g)"));
    }

    /** 验证初始负重上限不足以同时携带教材和报告，提交失败后仍能退出. */
    @Test
    void testSubmitWithoutEatingCookie() {
        String log = playUntilEnd(WinCondition.Result.MISSING_REPORT,
                "go east", "take book", "back", "go south",
                "take report", "go east", "submit", "quit");

        Assertions.assertTrue(log.contains("The report is too heavy. "
                + "Your carrying limit is 700 g."));
        Assertions.assertTrue(log.contains("You still need the report."));
        Assertions.assertFalse(log.contains("You win!"));
        Assertions.assertTrue(log.endsWith("Progress auto-saved. "
                + "Type 'continue' next time.\nThank you for playing.  "
                + "Good bye.\n"));
    }

    /** 验证传送后提交失败，回退并拾回丢弃的报告后可以再次提交并获胜. */
    @Test
    void testRetrySubmissionAfterTeleport() {
        String log = playUntilEnd(WinCondition.Result.READY, TO_OFFICE,
                "go east", "submit", "back", "drop report", "submit",
                "take report", "submit");

        Assertions.assertTrue(log.contains("Bring the book and report "
                + "to the computing admin office.\n"
                + "With both in your backpack, type 'submit' to win."));
        Assertions.assertTrue(log.contains("You have been teleported!"));
        Assertions.assertTrue(log.contains("You can only submit in the "
                + "computing admin office."));
        Assertions.assertTrue(log.contains("You still need the report."));
        Assertions.assertTrue(log.endsWith(
                "> The clerk stamps your report just as the bell rings.\n"
                + "You submit the book and the report. You win!\n"));
        Assertions.assertFalse(log.contains("Good bye."));
    }

    /** 验证已满足条件但选择退出时只显示告别信息，不会自动获胜. */
    @Test
    void testQuitWhenReady() {
        String log = playUntilEnd(WinCondition.Result.READY,
                TO_OFFICE, "quit");

        Assertions.assertTrue(log.endsWith("Progress auto-saved. "
                + "Type 'continue' next time.\nThank you for playing.  "
                + "Good bye.\n"));
        Assertions.assertFalse(log.contains("You win!"));
    }

    /** 验证存档中的魔法饼干可以在新一局中食用，并可继续收集物品直至获胜. */
    @Test
    void testLoadBeforeEatingCookie() {
        String first = playUntilEnd(WinCondition.Result.WRONG_ROOM,
                "go east", "take cookie", "save", "quit");
        Assertions.assertTrue(first.contains("Game saved to slot 'default'."));

        String next = playUntilEnd(WinCondition.Result.READY,
                "load", "eat cookie", "take book", "back",
                "go south", "take report", "go east", "submit");
        Assertions.assertTrue(next.contains("You eat the magic cookie. "
                + "Your carrying limit is now 1000 g."));
        Assertions.assertTrue(next.endsWith(
                "> The clerk stamps your report just as the bell rings.\n"
                + "You submit the book and the report. You win!\n"));
    }

    /** 验证读档恢复传送目的地和负重状态，回退一次即可返回办公室提交任务. */
    @Test
    void testWinAfterLoadingTeleport() {
        String first = playUntilEnd(WinCondition.Result.WRONG_ROOM,
                TO_OFFICE, "autolook on", "go east", "save trip", "quit");
        String theater = "You are in a lecture theater.\nExits: west\n"
                + "A half-finished proof fills the blackboard.\nItems:\n"
                + "- chalk x3 (5 g each, 15 g total): "
                + "White chalk for the board.\n"
                + "- microphone (160 g): A wireless microphone.\n";
        Assertions.assertTrue(first.contains("You have been teleported!\n"
                + theater + "> Game saved to slot 'trip'."));

        String next = playUntilEnd(WinCondition.Result.READY,
                "load trip", "items", "back", "submit");
        Assertions.assertTrue(next.contains("Game loaded from slot 'trip'.\n"
                + theater + "> Room items:"));
        Assertions.assertFalse(next.contains("You have been teleported!"));
        Assertions.assertTrue(next.contains(
                "Backpack total: 730 g (limit: 1000 g)"));
        Assertions.assertTrue(next.endsWith(
                "> The clerk stamps your report just as the bell rings.\n"
                + "You submit the book and the report. You win!\n"));
    }
}
