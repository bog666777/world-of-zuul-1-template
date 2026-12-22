package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Optional;
import java.util.Scanner;
import java.util.random.RandomGenerator;

/**
 * 创建校园地图和玩家，控制一次 World of Zuul 游戏的运行.
 *
 * <p>{@link Main} 创建游戏对象后调用 {@link #play()}。
 * 每轮循环从 {@link Parser} 取得一个 {@link Command}，
 * 再从共享的 {@link CommandWords} 注册表中查找处理器并执行命令。
 *
 * <p>命令注册表、输入读取器和输出流由外部传入。
 * 游戏通过共享的注册表完成命令识别与分派，并使用指定的输出流显示信息。
 *
 * <p>{@link Campus} 创建本局房间和物品，维护它们的固定标识。
 * 办公室东侧设有 {@link TeleportRoom}。
 * {@link Player} 保存玩家姓名和当前位置，负责移动及管理随身物品。
 * {@link GameSnapshot} 按固定标识记录游戏进度，恢复时使用本局的房间和物品。
 * 玩家通过 {@code save} 和 {@code load} 保存和恢复进度。
 * {@link SnapshotStore} 负责读写快照，读档时先校验快照再恢复本局状态。
 * 玩家输入 {@code submit} 时，由 {@link WinCondition} 检查当前位置及任务物品。
 *
 * @author Michael Kölling and David J. Barnes
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
public class Game {
    /** 玩家未指定存档名时使用的默认标识. */
    static final String DEFAULT_SLOT = "default";

    /** 与命令解析器共享的注册表，用于查找处理器及列出可用命令. */
    private final CommandWords commands;

    /** 负责读取玩家输入并解析命令的解析器. */
    private final Parser parser;

    /** 用于显示游戏信息、输入提示及命令执行结果的输出流. */
    private final PrintStream output;

    /** 本局游戏的玩家，负责移动以及在房间和背包之间转移物品. */
    private final Player player;

    /** 本局游戏的校园地图，保存房间、物品及相应的胜利条件. */
    private final Campus campus;

    /** 本局使用的数据库，实际读写时才打开连接. */
    private final GameDatabase database;

    /**
     * 使用指定的命令注册表、输入读取器和输出流创建游戏.
     *
     * <p>解析器与游戏共享同一个命令注册表，确保命令识别与分派保持一致。
     * 输入读取器和输出流由调用方提供，并由调用方管理其生命周期。
     * 玩家使用默认姓名 {@code Player}，从大学正门外出发。
     *
     * @param registry 保存命令词及对应处理器的注册表
     * @param input 用于读取玩家命令的输入读取器
     * @param out 用于显示游戏信息及操作结果的输出流
     */
    public Game(final CommandWords registry,
                final Scanner input,
                final PrintStream out) {
        this(registry, input, out, RandomGenerator.getDefault());
    }

    /**
     * 使用指定的随机数生成器创建游戏，便于复现饼干位置和传送结果.
     *
     * @param registry 保存命令词及对应处理器的注册表
     * @param input 用于读取玩家命令的输入读取器
     * @param out 用于显示游戏信息及操作结果的输出流
     * @param random 用于放置魔法饼干和选择传送目标的随机数生成器
     */
    Game(final CommandWords registry, final Scanner input,
         final PrintStream out, final RandomGenerator random) {
        this(registry, input, out, random, new GameDatabase());
    }

    /**
     * 使用指定的随机数生成器和数据库创建游戏，便于独立验证存档操作.
     *
     * @param registry 保存命令词及对应处理器的注册表
     * @param input 用于读取玩家命令的输入读取器
     * @param out 用于显示游戏信息及操作结果的输出流
     * @param random 用于放置魔法饼干和选择传送目标的随机数生成器
     * @param storage 保存游戏进度的数据库
     * @throws NullPointerException 如果数据库为 {@code null}
     */
    Game(final CommandWords registry, final Scanner input,
         final PrintStream out, final RandomGenerator random,
         final GameDatabase storage) {
        database = Objects.requireNonNull(storage, "storage");
        commands = registry;
        parser = new Parser(commands, input);
        output = out;

        campus = new Campus(random);
        player = new Player("Player", campus.getStartingRoom());
    }

    /**
     * 获取本局地图，供游戏状态记录和恢复时查询房间及物品.
     *
     * @return 当前游戏使用的校园地图
     */
    Campus getCampus() {
        return campus;
    }

    /**
     * 记录玩家状态及所有房间中的物品，保留当前游戏进度.
     *
     * @return 与后续操作互不影响的游戏快照
     * @throws IllegalArgumentException 如果当前状态与校园地图不符
     */
    GameSnapshot createSnapshot() {
        return GameSnapshot.capture(campus, player);
    }

    /**
     * 将当前进度保存到指定存档，保存过程中不改变玩家或房间的状态.
     *
     * @param slot 要写入的存档标识
     * @throws IllegalArgumentException 如果标识为空白或当前游戏状态无效
     * @throws SQLException 如果数据库访问或存档写入失败
     */
    void saveGame(final String slot) throws SQLException {
        SnapshotStore store = new SnapshotStore(database, slot);
        store.save(createSnapshot());
    }

    /**
     * 读取指定存档，使用本局的房间和物品恢复进度.
     *
     * <p>读取完成后再恢复快照。存档不存在、读取失败或快照无效时，
     * 玩家的位置、移动历史、背包及各房间的物品均保持不变。
     *
     * @param slot 要读取的存档标识
     * @return 恢复成功时返回 {@code true}，存档不存在时返回 {@code false}
     * @throws IllegalArgumentException 如果标识为空白或快照与本局游戏不符
     * @throws SQLException 如果数据库访问失败或存档记录不一致
     */
    boolean loadGame(final String slot) throws SQLException {
        SnapshotStore store = new SnapshotStore(database, slot);
        Optional<GameSnapshot> snapshot = store.load();
        snapshot.ifPresent(this::restoreSnapshot);
        return snapshot.isPresent();
    }

    /**
     * 将游戏恢复到快照所记录的状态，校验失败时保留原有进度.
     *
     * @param snapshot 要恢复的游戏快照
     * @throws NullPointerException 如果快照为 {@code null}
     * @throws IllegalArgumentException 如果快照与本局地图或游戏规则不符
     */
    void restoreSnapshot(final GameSnapshot snapshot) {
        snapshot.restore(campus, player);
    }

    /**
     * 检查玩家是否已在办公室备齐任务物品，保留游戏当前状态.
     *
     * @return 本局游戏的胜利条件检查结果
     */
    WinCondition.Result checkWinCondition() {
        return campus.getWinCondition().check(getPlayer());
    }

    /**
     * 显示欢迎信息并启动命令处理循环.
     *
     * <p>每轮循环先显示输入提示，再由解析器读取命令。
     * 提交成功或主动退出时，相应的处理器显示结束信息并通知主循环停止。
     *
     * @throws java.util.NoSuchElementException 如果等待命令时输入已结束
     * @throws IllegalStateException 如果输入读取器已关闭
     */
    public void play() {
        printWelcome();

        boolean finished = false;

        while (!finished) {
            // 提示符不包含换行符，读取命令前主动刷新输出流。
            output.print("> ");
            output.flush();

            Command command = parser.getCommand();

            // 根据命令处理器的返回值决定是否继续读取输入。
            finished = processCommand(command);
        }
    }

    /** 输出欢迎语、任务目标、帮助提示及起始房间的信息. */
    private void printWelcome() {
        output.println();
        output.println("Welcome to the World of Zuul!");
        showGoal();
        output.println("Type 'help' if you need help.");
        output.println();
        output.println(getCurrentRoom().getLongDescription());
    }

    /**
     * 从注册表查找处理器并执行本轮命令.
     *
     * @param command 解析器返回的命令对象，也可能表示未知命令
     * @return 处理器请求结束游戏时返回 {@code true}，其余情况返回 {@code false}
     */
    private boolean processCommand(final Command command) {
        CommandHandler handler =
                commands.getHandler(command.getCommandWord());

        // 空白行和未知命令都找不到处理器，提示玩家后继续下一轮。
        if (handler == null) {
            output.println("I don't know what you mean...");
            return false;
        }

        return handler.execute(command, this);
    }

    /**
     * 获取本局游戏的玩家，供命令处理器查询背包或操作随身物品.
     *
     * @return 当前游戏的玩家
     */
    Player getPlayer() {
        return player;
    }

    /**
     * 获取玩家当前所在的房间，供命令处理器查看位置及物品.
     *
     * @return 玩家当前所在的房间
     */
    Room getCurrentRoom() {
        return player.getCurrentRoom();
    }

    /**
     * 将移动请求交给 {@link Player#tryMove(String)}，供命令处理器获取结果.
     *
     * @param direction 玩家指定的移动方向
     * @return 移动后所在的房间，指定方向没有出口时返回 {@code null}
     */
    Room tryMove(final String direction) {
        return player.tryMove(direction);
    }

    /**
     * 将一行游戏信息写入当前游戏使用的输出流.
     *
     * <p>命令处理器通过此方法显示操作结果，
     * 无需自行选择输出设备或管理输出流。
     *
     * @param message 需要显示的文本，空字符串用于输出空行
     */
    void printLine(final String message) {
        output.println(message);
    }

    /** 在游戏开始和玩家请求帮助时显示任务物品、提交地点及获胜方式. */
    void showGoal() {
        printLine("Bring the book and report to the computing admin office.");
        printLine("With both in your backpack, type 'submit' to win.");
    }

    /**
     * 按注册顺序显示当前游戏支持的全部命令.
     *
     * <p>命令列表由 {@link CommandWords} 生成，
     * 游戏负责将其写入指定的输出流。
     */
    void showCommands() {
        output.println(commands.getCommandList());
    }
}
