package cn.edu.whut.sept.zuul;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 验证存档和用户设置命令的参数、执行结果及失败后的游戏状态.
 *
 * <p>通过实际的命令解析器和注册表执行命令。每个用例使用独立的临时数据库，
 * 同一个用例中的多局游戏共享已保存的进度和设置。
 * 核对不同中文存档之间的隔离，以及名称含隐藏空格时的处理结果。
 *
 * @author 彭鸿伟
 * @version 0.8.1-SNAPSHOT
 */
final class PersistenceCommandTest extends DatabaseTestSupport {

    /** 命令解析和处理器查询使用同一张注册表. */
    private final CommandWords commands;

    /** 逐条执行命令时游戏本身不需要从控制台读取输入. */
    private final Scanner input = new Scanner("");

    /** 记录本次启动或最近一次执行命令的输出. */
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();

    /** 将游戏输出写入内存，保留中文姓名. */
    private final PrintStream output =
            new PrintStream(buffer, true, StandardCharsets.UTF_8);

    /** 当前游戏实例，重新启动时替换. */
    private Game game;

    /** 创建本用例中各局游戏共用的命令注册表. */
    PersistenceCommandTest() {
        commands = new CommandWords();
    }

    /** 在相同数据库上创建新游戏，按程序入口的顺序读取已有设置. */
    @BeforeEach
    void startGame() {
        buffer.reset();
        game = new Game(commands, input, output, new Random(0), getDatabase());
        game.loadSettings();
    }

    /** 关闭当前用例的输入和输出流. */
    @AfterEach
    void closeResources() {
        input.close();
        output.close();
    }

    /**
     * 统一不同平台的换行符，去除输出末尾的空白.
     *
     * @return 便于与预期提示比较的文本
     */
    private String getOutput() {
        return buffer.toString(StandardCharsets.UTF_8)
                .replace("\r\n", "\n").stripTrailing();
    }

    /**
     * 解析一行输入并执行对应的命令，检查游戏仍可继续.
     *
     * @param line 模拟玩家输入的一行命令
     * @return 本次执行的输出
     */
    private String run(final String line) {
        buffer.reset();
        try (Scanner reader = new Scanner(line)) {
            Command command = new Parser(commands, reader).getCommand();
            CommandHandler handler =
                    commands.getHandler(command.getCommandWord());
            Assertions.assertNotNull(handler, line);
            Assertions.assertFalse(handler.execute(command, game), line);
        }
        return getOutput();
    }

    /**
     * 核对设置查询中分别显示的当前姓名、默认姓名和自动查看开关.
     *
     * @param current 当前玩家姓名
     * @param next 新游戏使用的姓名
     * @param option 开关状态
     */
    private void assertSettings(final String current, final String next,
                                final String option) {
        Assertions.assertEquals("Current player: " + current
                + "\nName for new games: " + next + "\nAuto-look: " + option,
                run("settings"));
    }

    /** 验证启动、查看设置和拒绝不合法的命令均不会创建数据库. */
    @Test
    void testInvalidArguments() {
        Assertions.assertTrue(getDatabase().isMissing());
        GameSnapshot before = game.createSnapshot();
        for (String line : List.of("name", "name A B", "autolook",
                "autolook yes", "autolook on extra", "settings on",
                "save a b", "load a b", "save A\u0001B", "load A\u0001B")) {
            Assertions.assertTrue(run(line).startsWith("Type '"), line);
        }
        assertSettings("Player", "Player", "off");
        assertSnapshotEquals(before, game.createSnapshot());
        Assertions.assertTrue(getDatabase().isMissing());
    }

    /** 验证重启后能读回中文姓名，并按中文存档名分别恢复正门和酒吧的进度. */
    @Test
    void testChineseSlotsAfterRestart() {
        run("name 小林");
        GameSnapshot entrance = game.createSnapshot();
        run("save 春天");
        run("go west");
        GameSnapshot pub = game.createSnapshot();
        run("save 秋天");
        Assertions.assertNotEquals(entrance.getCurrentRoomId(),
                pub.getCurrentRoomId());

        startGame();
        assertSettings("小林", "小林", "off");
        run("go east");
        run("load 春天");
        assertSnapshotEquals(entrance, game.createSnapshot());
        run("load 秋天");
        assertSnapshotEquals(pub, game.createSnapshot());
    }

    /** 验证不换行空格和零宽空格不会被写入当前姓名或新游戏的默认姓名. */
    @Test
    void testHiddenSpacesInPlayerName() {
        run("name Lin");
        for (String name : List.of("\u00a0", "\u200b", "A\u00a0", "A\u200b")) {
            String reply = run("name " + name);
            Assertions.assertTrue(reply.startsWith("Type 'name "));
            assertSettings("Lin", "Lin", "off");
        }
        startGame();
        assertSettings("Lin", "Lin", "off");
    }

    /**
     * 验证含隐藏空格的存档名既不会覆盖原档，也不会误读同名的旧进度.
     *
     * @throws SQLException 如果读写临时存档失败
     */
    @Test
    void testHiddenSpacesInSlotName() throws SQLException {
        GameSnapshot entrance = game.createSnapshot();
        run("save A");
        run("go east");
        GameSnapshot theater = game.createSnapshot();
        for (String slot : List.of("A\u00a0", "A\u200b")) {
            SnapshotStore legacy = new SnapshotStore(getDatabase(), slot);
            String save = run("save " + slot);
            Assertions.assertTrue(save.startsWith("Type 'save'"));
            Assertions.assertTrue(legacy.load().isEmpty());
            assertSnapshotEquals(theater, game.createSnapshot());

            // 在临时库中模拟旧版本曾经允许写入的名称。
            legacy.save(entrance);
            String load = run("load " + slot);
            Assertions.assertTrue(load.startsWith("Type 'load'"));
            assertSnapshotEquals(theater, game.createSnapshot());
            assertSnapshotEquals(entrance, legacy.load().orElseThrow());
        }
        run("load A");
        assertSnapshotEquals(entrance, game.createSnapshot());
    }

    /** 验证多余参数不会覆盖已有存档或误读存档替换当前进度. */
    @Test
    void testProtectExistingSlot() {
        run("take key");
        GameSnapshot saved = game.createSnapshot();
        Assertions.assertEquals("Game saved to slot 'Lab'.", run("save Lab"));
        run("go south");
        GameSnapshot current = game.createSnapshot();

        Assertions.assertTrue(run("save Lab extra").startsWith("Type 'save'"));
        Assertions.assertTrue(run("load Lab extra").startsWith("Type 'load'"));
        assertSnapshotEquals(current, game.createSnapshot());
        run("load Lab");
        assertSnapshotEquals(saved, game.createSnapshot());
    }

    /** 验证无参数命令使用默认存档，读写指定名称的存档不会影响默认存档. */
    @Test
    void testSwitchBetweenSlots() {
        run("take map");
        GameSnapshot first = game.createSnapshot();
        Assertions.assertEquals("Game saved to slot 'default'.", run("save"));
        run("go south");
        run("drop map");
        run("take report");
        GameSnapshot second = game.createSnapshot();
        run("save 实验室");

        startGame();
        Assertions.assertTrue(run("load").startsWith(
                "Game loaded from slot 'default'.\n"));
        assertSnapshotEquals(first, game.createSnapshot());
        Assertions.assertTrue(run("load 实验室").startsWith(
                "Game loaded from slot '实验室'.\n"));
        assertSnapshotEquals(second, game.createSnapshot());
    }

    /** 验证读取不存在的存档后，玩家仍能带着原有背包物品回退. */
    @Test
    void testMissingSlot() {
        run("go south");
        run("take report");
        GameSnapshot before = game.createSnapshot();
        Assertions.assertEquals("No saved game in slot 'missing'.",
                run("load missing"));
        assertSnapshotEquals(before, game.createSnapshot());
        run("back");
        Assertions.assertEquals("outside",
                game.createSnapshot().getCurrentRoomId());
        Assertions.assertEquals(List.of("lab_report"),
                game.createSnapshot().getInventory());
    }

    /**
     * 验证游戏规则不允许的负重与无法读取的移动记录有不同提示，均保留当前进度.
     *
     * @throws SQLException 如果准备异常存档失败
     */
    @Test
    void testInvalidAndUnreadableSaves() throws SQLException {
        run("go south");
        run("save old");
        run("take report");
        run("go east");
        GameSnapshot before = game.createSnapshot();
        executeSql("UPDATE game_save SET max_weight = 1");
        Assertions.assertEquals("Invalid save in slot 'old'. "
                + "Your current game is unchanged.", run("load old"));
        assertSnapshotEquals(before, game.createSnapshot());

        executeSql("UPDATE game_save SET max_weight = "
                + Player.DEFAULT_MAX_WEIGHT);
        executeSql("UPDATE room_history SET position = 1");
        Assertions.assertEquals("Could not read slot 'old'. "
                + "Your current game is unchanged.", run("load old"));
        assertSnapshotEquals(before, game.createSnapshot());
    }

    /** 验证读旧档只恢复本局姓名，切换自动查看也不会把旧姓名写入默认设置. */
    @Test
    void testSettingsSurviveNewGameAndOldSave() {
        run("name 小明");
        run("take key");
        run("go south");
        run("save old");
        run("name Alex");
        run("autolook on");
        assertSettings("Alex", "Alex", "on");

        startGame();
        assertSettings("Alex", "Alex", "on");
        run("load old");
        assertSettings("小明", "Alex", "on");
        run("autolook off");
        assertSettings("小明", "Alex", "off");
        startGame();
        assertSettings("Alex", "Alex", "off");
    }

    /** 验证成功到达时按开关显示物品，失败时不显示，手动查看不受影响. */
    @Test
    void testAutoLookOnArrival() {
        run("autolook on");
        String arrival = run("go east");
        Assertions.assertEquals(run("look"), arrival);
        Assertions.assertTrue(arrival.contains("\nItems:\n- book"));
        run("save there");
        Assertions.assertEquals("There is no door!", run("go north"));
        String back = run("back");
        Assertions.assertEquals(run("look"), back);
        Assertions.assertTrue(back.contains("\nItems:\n- map"));
        Assertions.assertEquals("Game loaded from slot 'there'.\n" + arrival,
                run("load there"));

        run("autolook off");
        run("back");
        String description = run("go east");
        Assertions.assertEquals(game.getCurrentRoom().getLongDescription(),
                description);
        Assertions.assertEquals(arrival, run("look"));
    }

    /**
     * 验证数据库拒绝更新时内存与磁盘仍保持原设置，恢复写入后可以重试.
     *
     * @throws SQLException 如果创建或移除触发器失败
     */
    @Test
    void testFailedSettingUpdate() throws SQLException {
        run("name Alex");
        run("autolook on");
        executeSql("CREATE TRIGGER deny_change BEFORE UPDATE ON user_setting "
                + "BEGIN SELECT RAISE(IGNORE); END");
        Assertions.assertTrue(run("name Blair").startsWith(
                "Could not save the name."));
        Assertions.assertTrue(run("autolook off").startsWith(
                "Could not save auto-look."));
        assertSettings("Alex", "Alex", "on");
        startGame();
        assertSettings("Alex", "Alex", "on");

        executeSql("DROP TRIGGER deny_change");
        run("name Blair");
        run("autolook off");
        assertSettings("Blair", "Blair", "off");
    }

    /**
     * 验证数据库版本不兼容时按默认设置启动，存取失败后仍可继续移动.
     *
     * @throws SQLException 如果修改测试数据库版本失败
     */
    @Test
    void testUnavailableDatabase() throws SQLException {
        executeSql("PRAGMA user_version = 999");
        startGame();
        Assertions.assertEquals("Could not read settings. "
                + "Using default settings.", getOutput());
        assertSettings("Player", "Player", "off");
        run("take key");
        run("go south");
        GameSnapshot before = game.createSnapshot();
        Assertions.assertTrue(run("save").startsWith(
                "Could not save the game."));
        Assertions.assertTrue(run("load").startsWith("Could not read slot"));
        assertSnapshotEquals(before, game.createSnapshot());
        run("back");
        Assertions.assertSame(game.getCampus().getStartingRoom(),
                game.getCurrentRoom());
    }

    /** 验证当前房间混入未登记的物品后，保存失败不会覆盖原有进度. */
    @Test
    void testInvalidStateCannotOverwrite() {
        run("go south");
        GameSnapshot original = game.createSnapshot();
        run("save");
        game.getCurrentRoom().addItem(new Item("key", "A copy.", 1));
        Assertions.assertEquals("The current game state cannot be saved.",
                run("save"));

        startGame();
        run("load");
        assertSnapshotEquals(original, game.createSnapshot());
    }
}
