package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 对移动、回退、背包、帮助、任务提交及退出命令的处理器进行单元测试.
 *
 * <p>记录命令执行过程中的输出，验证各命令的参数检查、执行结果及返回值。
 * 普通移动用例模拟目标房间，传送用例通过实际移动核对提示和到达位置。
 * 对带多余参数的移动及物品命令，检查用法提示和执行前后的游戏状态。
 * 提交用例指定胜利条件的检查结果，核对相应提示和是否结束游戏。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
final class CommandHandlerTest {

    /** 当前用例指定的玩家负重上限，单位为克. */
    private static final int LIMIT = 100;

    /** 每个用例使用的测试房间. */
    private final Room room = new Room("in a store");

    /** 使用自定义负重上限，检查命令是否读取实际的玩家状态. */
    private final Player testPlayer = new Player("Alex", room, LIMIT);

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

    /** 提交用例指定的判定结果，未设置时不应检查胜利条件. */
    private WinCondition.Result submissionResult;

    /** 供命令处理器查询玩家、模拟移动及输出信息的游戏实例. */
    private final Game game;

    /** 使用独立的测试玩家和模拟的移动结果，避免依赖实际地图. */
    CommandHandlerTest() {
        game = new Game(commands, input, output, new Random(0)) {
            /**
             * 提供用例设置的玩家.
             *
             * @return 测试玩家
             */
            @Override
            Player getPlayer() {
                return testPlayer;
            }

            /**
             * 提供测试玩家当前所在的房间.
             *
             * @return 用于核对物品清单的房间
             */
            @Override
            Room getCurrentRoom() {
                return testPlayer.getCurrentRoom();
            }

            /**
             * 返回提交用例指定的判定结果.
             *
             * @return 当前测试模拟的胜利条件检查结果
             */
            @Override
            WinCondition.Result checkWinCondition() {
                Assertions.assertNotNull(submissionResult,
                        "本次命令不应检查胜利条件");
                return submissionResult;
            }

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
    }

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
     * 执行一条命令，核对输出并验证游戏仍可继续.
     *
     * @param word 已注册的命令词
     * @param argument 参数，省略参数时为 {@code null}
     * @param lines 期望输出的各行文本
     */
    private void assertReply(final String word, final String argument,
                             final String... lines) {
        buffer.reset();
        Command command = new Command(word, argument);
        CommandHandler handler = commands.getHandler(word);
        Assertions.assertNotNull(handler);
        Assertions.assertFalse(handler.execute(command, game));
        String actual = buffer.toString(StandardCharsets.UTF_8)
                .replace("\r\n", "\n");
        Assertions.assertEquals(String.join("\n", lines) + "\n", actual);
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

    /** 验证经过传送房间时只提示一次，并显示实际到达的房间及出口. */
    @Test
    void testGoThroughTeleportRoom() {
        // 使用真实的移动逻辑，并指定唯一目标，避免依赖随机结果。
        Game session = new Game(commands, input, output, new Random(0));
        Room start = session.getCurrentRoom();
        Room garden = new Room("in a garden");
        garden.setExit("west", start);
        start.setExit("north", new TeleportRoom("in a portal",
                List.of(garden), new Random(0)));

        CommandHandler handler = commands.getHandler("go");
        Assertions.assertNotNull(handler);
        Assertions.assertFalse(handler.execute(
                new Command("go", "north"), session));
        Assertions.assertSame(garden, session.getCurrentRoom());
        Assertions.assertEquals("Blue light floods the doorway. "
                + "The floor drops away.\nYou have been teleported!\n"
                + "You are in a garden.\nExits: west", getOutput());

        // 随后的普通移动只显示房间信息。
        buffer.reset();
        Assertions.assertFalse(handler.execute(
                new Command("go", "west"), session));
        Assertions.assertSame(start, session.getCurrentRoom());
        Assertions.assertEquals(start.getLongDescription(), getOutput());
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

    /** 验证连续执行两次 {@code back} 时，依次显示各房间的描述和出口. */
    @Test
    void testBackDisplaysEachPreviousRoom() {
        Room hall = new Room("in a hall");
        Room lab = new Room("in a lab");
        room.setExit("east", hall);
        hall.setExit("south", lab);
        Assertions.assertSame(hall, testPlayer.tryMove("east"));
        Assertions.assertSame(lab, testPlayer.tryMove("south"));

        assertReply("back", null, "You are in a hall.", "Exits: south");
        Assertions.assertSame(hall, testPlayer.getCurrentRoom());
        assertReply("back", null, "You are in a store.", "Exits: east");
        Assertions.assertSame(room, testPlayer.getCurrentRoom());
    }

    /** 验证没有移动记录时给出提示，玩家留在原房间. */
    @Test
    void testBackWithoutHistory() {
        assertReply("back", null, "There is no previous room.");
        Assertions.assertSame(room, testPlayer.getCurrentRoom());
    }

    /** 验证多余参数不会改变当前位置或消耗下一次回退所需的记录. */
    @Test
    void testBackWithArgumentKeepsHistory() {
        Room lab = new Room("in a lab");
        room.setExit("east", lab);
        Assertions.assertSame(lab, testPlayer.tryMove("east"));

        assertReply("back", "east", "Type 'back' without an argument.");
        Assertions.assertSame(lab, testPlayer.getCurrentRoom());
        assertReply("back", null, room.getLongDescription());
        Assertions.assertSame(room, testPlayer.getCurrentRoom());
    }

    /**
     * 验证帮助命令显示任务目标、负重提示、存取进度及用户设置用法和命令列表.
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
        Assertions.assertTrue(result.contains(
                "Bring the book and report to the computing admin office."));
        Assertions.assertTrue(result.contains("type 'submit' to win."));
        Assertions.assertTrue(result.contains("'take cookie'"));
        Assertions.assertTrue(result.contains("'eat cookie'"));
        Assertions.assertTrue(result.contains("'save' for the default slot"));
        Assertions.assertTrue(result.contains("'save <name>'"));
        Assertions.assertTrue(result.contains("replaces its contents"));
        Assertions.assertTrue(result.contains("'load' for the default slot"));
        Assertions.assertTrue(result.contains("'load <name>'"));
        Assertions.assertTrue(result.contains("replaces unsaved progress"));
        Assertions.assertTrue(result.contains("'name <player>'"));
        Assertions.assertTrue(result.contains("'autolook on'"));
        Assertions.assertTrue(result.contains("'autolook off'"));
        Assertions.assertTrue(result.contains("'settings'"));
        Assertions.assertTrue(result.endsWith(expected));
        Assertions.assertTrue(directions.isEmpty());
    }

    /**
     * 验证不带参数的退出命令显示告别信息并请求结束游戏.
     */
    @Test
    void testQuitWithoutArgument() {
        QuitHandler handler = new QuitHandler();
        Command command = new Command("quit", null);

        boolean finished = handler.execute(command, game);

        Assertions.assertTrue(finished);
        Assertions.assertEquals(
                "Thank you for playing.  Good bye.", getOutput());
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

    /** 验证拾取及丢弃命令将同一件物品在房间和背包之间转移. */
    @Test
    void testTakeAndDrop() {
        final Item key = new Item("key", "A key.", 10);
        room.addItem(key);
        assertReply("take", "key", "You take the key.");
        Assertions.assertTrue(room.getItems().isEmpty());
        Assertions.assertEquals(List.of(key), testPlayer.getItems());

        assertReply("drop", "key", "You drop the key.");
        Assertions.assertEquals(List.of(key), room.getItems());
        Assertions.assertTrue(testPlayer.getItems().isEmpty());
    }

    /**
     * 解析带多余参数的输入，核对处理器给出用法提示且游戏仍可继续.
     *
     * @param line 玩家输入的一整行命令
     */
    private void assertExtraWordsRejected(final String line) {
        buffer.reset();
        try (Scanner reader = new Scanner(line)) {
            Command command = new Parser(commands, reader).getCommand();
            Assertions.assertTrue(command.hasExtraWords(), line);
            String word = command.getCommandWord();
            CommandHandler handler = commands.getHandler(word);
            Assertions.assertNotNull(handler, line);
            Assertions.assertFalse(handler.execute(command, game), line);
            String usage = "Type '" + word + " ";
            Assertions.assertTrue(getOutput().startsWith(usage), line);
        }
    }

    /** 验证移动命令带多余参数时不请求移动，也不增加回退记录. */
    @Test
    void testGoWithExtraWords() {
        destination = new Room("in a lecture theater");
        assertExtraWordsRejected("go east now");
        Assertions.assertTrue(directions.isEmpty());
        Assertions.assertSame(room, testPlayer.getCurrentRoom());
        Assertions.assertNull(testPlayer.tryGoBack());
    }

    /**
     * 按顺序在测试房间放置地图和钥匙.
     *
     * @return 可用于比较物品归属和顺序的初始清单
     */
    private List<Item> placeMapAndKey() {
        final Item map = new Item("map", "A map.", 20);
        final Item key = new Item("key", "A key.", 35);
        room.addItem(map);
        room.addItem(key);
        return List.of(map, key);
    }

    /** 验证一次输入多件物品时不拾取第一件，房间内的物品顺序保持不变. */
    @Test
    void testTakeWithExtraWords() {
        List<Item> initial = placeMapAndKey();
        assertExtraWordsRejected("take map and key");
        Assertions.assertEquals(initial, room.getItems());
        Assertions.assertTrue(testPlayer.getItems().isEmpty());
        Assertions.assertEquals(0, testPlayer.getCarriedWeightInGrams());
    }

    /** 验证丢弃单件或全部物品时多余参数不会改变物品归属及背包负重. */
    @Test
    void testDropWithExtraWords() {
        List<Item> initial = placeMapAndKey();
        testPlayer.takeItem("map");
        testPlayer.takeItem("key");
        int weight = testPlayer.getCarriedWeightInGrams();
        for (String line : List.of("drop all except key", "drop key now")) {
            assertExtraWordsRejected(line);
            Assertions.assertEquals(initial, testPlayer.getItems());
            Assertions.assertTrue(room.getItems().isEmpty());
            Assertions.assertEquals(weight,
                    testPlayer.getCarriedWeightInGrams());
        }
    }

    /** 验证带多余参数的食用命令保留饼干及原有负重上限. */
    @Test
    void testEatWithExtraWords() {
        Item cookie = Item.createMagicCookie();
        room.addItem(cookie);
        testPlayer.takeItem("cookie");
        assertExtraWordsRejected("eat cookie later");
        Assertions.assertEquals(List.of(cookie), testPlayer.getItems());
        Assertions.assertEquals(cookie.getWeightInGrams(),
                testPlayer.getCarriedWeightInGrams());
        Assertions.assertEquals(LIMIT, testPlayer.getMaxWeightInGrams());
    }

    /** 验证需要物品名称的命令缺少参数时提示正确用法. */
    @Test
    void testMissingArguments() {
        assertReply("take", null, "Take what?");
        assertReply("drop", null, "Drop what?");
        assertReply("eat", null, "Eat what?");
    }

    /** 验证房间或背包中找不到指定物品时的提示. */
    @Test
    void testMissingItem() {
        assertReply("take", "key", "There is no key here.");
        assertReply("drop", "key", "You are not carrying the key.");
    }

    /** 验证超重提示使用当前负重上限，拾取失败时物品仍在房间内. */
    @Test
    void testTakeTooHeavy() {
        final Item book = new Item("book", "A book.", LIMIT + 1);
        room.addItem(book);
        assertReply("take", "book", "The book is too heavy. "
                + "Your carrying limit is 100 g.");
        Assertions.assertEquals(List.of(book), room.getItems());
        Assertions.assertTrue(testPlayer.getItems().isEmpty());
    }

    /** 验证全部丢弃成功后再次执行命令时提示背包为空. */
    @Test
    void testDropAll() {
        List<Item> initial = placeMapAndKey();
        testPlayer.takeItem("map");
        testPlayer.takeItem("key");

        assertReply("drop", "all", "You drop all your items.");
        assertReply("drop", "all", "Your backpack is empty.");
        Assertions.assertEquals(initial, room.getItems());
        Assertions.assertTrue(testPlayer.getItems().isEmpty());
    }

    /** 验证房间和背包均为空时仍显示总重量及负重上限. */
    @Test
    void testEmptyLists() {
        assertReply("items", null,
                "Room items:", "There are no items here.",
                "Room total: 0 g", "Backpack items:",
                "Your backpack is empty.",
                "Backpack total: 0 g (limit: 100 g)");
    }

    /** 验证清单保留同名物品，分别按顺序列出物品并统计总重量. */
    @Test
    void testItemsOrderAndTotals() {
        final Item key = new Item("key", "A key.", 10);
        final Item map = new Item("map", "A map.", 20);
        final Item red = new Item("pen", "A red pen.", 5);
        final Item blue = new Item("pen", "A blue pen.", 7);
        room.addItem(key);
        room.addItem(map);
        room.addItem(red);
        room.addItem(blue);
        testPlayer.takeItem("map");
        testPlayer.takeItem("key");

        assertReply("items", null,
                "Room items:", "- pen (5 g)", "- pen (7 g)",
                "Room total: 12 g", "Backpack items:",
                "- map (20 g)", "- key (10 g)",
                "Backpack total: 30 g (limit: 100 g)");
        Assertions.assertEquals(List.of(red, blue), room.getItems());
        Assertions.assertEquals(List.of(map, key), testPlayer.getItems());
    }

    /** 验证查看清单时拒绝多余参数. */
    @Test
    void testItemsWithArgument() {
        assertReply("items", "all", "Type 'items' without an argument.");
    }

    /** 验证不能食用其他物品或尚未拾取的魔法饼干. */
    @Test
    void testInvalidFood() {
        Item cookie = Item.createMagicCookie();
        room.addItem(cookie);
        assertReply("eat", "cookie", "You are not carrying a magic cookie.");
        Assertions.assertEquals(List.of(cookie), room.getItems());
        testPlayer.takeItem("cookie");
        assertReply("eat", "map", "You can only eat a magic cookie.");
        Assertions.assertEquals(List.of(cookie), testPlayer.getItems());
        Assertions.assertEquals(LIMIT, testPlayer.getMaxWeightInGrams());
    }

    /** 验证成功食用后清单反映新的负重上限，且无法重复食用. */
    @Test
    void testEatCookieUpdatesLimit() {
        room.addItem(Item.createMagicCookie());
        testPlayer.takeItem("cookie");
        assertReply("eat", "cookie", "You eat the magic cookie. "
                + "Your carrying limit is now 400 g.");
        assertReply("eat", "cookie", "You are not carrying a magic cookie.");
        assertReply("items", null,
                "Room items:", "There are no items here.",
                "Room total: 0 g", "Backpack items:",
                "Your backpack is empty.",
                "Backpack total: 0 g (limit: 400 g)");
    }

    /** 验证携带多余参数时只提示用法，跳过胜利条件检查. */
    @Test
    void testSubmitWithArgument() {
        assertReply("submit", "book", "Type 'submit' without an argument.");
    }

    /** 验证在其他地点提交时提示正确的提交地点，游戏继续. */
    @Test
    void testSubmitInWrongRoom() {
        submissionResult = WinCondition.Result.WRONG_ROOM;
        assertReply("submit", null,
                "You can only submit in the computing admin office.");
    }

    /** 验证物品不齐时准确提示缺少的物品，允许再次提交. */
    @Test
    void testSubmitWithMissingItems() {
        submissionResult = WinCondition.Result.MISSING_BOTH;
        assertReply("submit", null,
                "You need both the book and the report in your backpack.");
        submissionResult = WinCondition.Result.MISSING_BOOK;
        assertReply("submit", null, "You still need the book.");
        submissionResult = WinCondition.Result.MISSING_REPORT;
        assertReply("submit", null, "You still need the report.");
    }

    /** 验证提交成功时显示胜利信息并通知游戏结束. */
    @Test
    void testSuccessfulSubmission() {
        submissionResult = WinCondition.Result.READY;
        CommandHandler handler = commands.getHandler("submit");
        Assertions.assertNotNull(handler);
        Assertions.assertTrue(handler.execute(
                new Command("submit", null), game));
        Assertions.assertEquals("The clerk stamps your report "
                + "just as the bell rings.\n"
                + "You submit the book and the report. You win!",
                getOutput());
    }
}
