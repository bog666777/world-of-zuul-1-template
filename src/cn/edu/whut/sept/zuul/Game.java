package cn.edu.whut.sept.zuul;

import java.io.PrintStream;
import java.sql.SQLException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * 创建校园地图和玩家，控制一次 World of Zuul 游戏的运行.
 *
 * <p>{@link Main} 创建游戏对象后先调用 {@link #loadSettings()}，
 * 再通过 {@link #play()} 启动游戏。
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
 * 读档只恢复存档中的玩家姓名，保留新游戏使用的姓名和自动查看物品的设置。
 * 玩家输入 {@code submit} 时，由 {@link WinCondition} 检查当前位置及任务物品。
 *
 * @author Michael Kölling and David J. Barnes
 * @author 彭鸿伟
 * @version 1.2.0
 */
public class Game {
    /** 玩家未指定存档名时使用的默认标识. */
    static final String DEFAULT_SLOT = "default";

    /** 内部存档名包含空格，与任何单词形式的手动存档名隔离. */
    static final String AUTO_SLOT = "auto save";

    /** 与命令解析器共享的注册表，用于查找处理器及列出可用命令. */
    private final CommandWords commands;

    /** 负责读取玩家输入并解析命令的解析器. */
    private final Parser parser;

    /** 用于显示游戏信息、输入提示及命令执行结果的输出流. */
    private final PrintStream output;

    /** 共享游客存档与账号索引，始终指向原始数据库. */
    private final GameDatabase guest;

    /** 创建每一局新校园时使用的随机数生成器. */
    private final RandomGenerator generator;

    /** 新局或最近一次自动存档的基准，手动读档后置空. */
    private GameSnapshot checkpoint;

    /** 当前本地账号，游客模式为 null. */
    private String account;

    /** 控制台提供无回显输入，重定向和测试时复用原扫描器. */
    private Supplier<char[]> passwordReader;

    /** 本局游戏的玩家，负责移动以及在房间和背包之间转移物品. */
    private Player player;

    /** 本局游戏的校园地图，保存房间、物品及相应的胜利条件. */
    private Campus campus;

    /** 本局使用的数据库，实际读写时才打开连接. */
    private GameDatabase database;

    /** 分别保存玩家姓名及自动查看物品的开关，独立于游戏存档. */
    private SettingsStore settingsStore;

    /** 当前生效的用户设置，启动时由程序入口请求读取. */
    private UserSettings settings = UserSettings.DEFAULTS;

    /**
     * 使用指定的命令注册表、输入读取器和输出流创建游戏.
     *
     * <p>解析器与游戏共享同一个命令注册表，确保命令识别与分派保持一致。
     * 输入读取器和输出流由调用方提供，并由调用方管理其生命周期。
     * 玩家从大学正门外出发，读取设置前使用默认姓名 {@code Player}。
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
     * @param storage 保存游戏进度和用户设置的数据库
     * @throws NullPointerException 如果数据库为 {@code null}
     */
    Game(final CommandWords registry, final Scanner input,
         final PrintStream out, final RandomGenerator random,
         final GameDatabase storage) {
        guest = Objects.requireNonNull(storage, "storage");
        generator = random;
        passwordReader = () -> {
            out.print("Password: ");
            out.flush();
            return input.hasNextLine() ? input.nextLine().toCharArray() : null;
        };
        commands = registry;
        parser = new Parser(commands, input);
        output = out;

        startSession(null, guest, UserSettings.DEFAULTS);
    }

    /**
     * 为指定身份创建全新的校园、玩家和存储对象.
     *
     * @param user 账号名，游客为 null
     * @param storage 该身份的游戏数据库
     * @param preferences 该身份的用户设置
     */
    private void startSession(final String user, final GameDatabase storage,
                              final UserSettings preferences) {
        Campus fresh = new Campus(generator);
        Player next = new Player(preferences.getPlayerName(),
                fresh.getStartingRoom());
        account = user;
        database = storage;
        settingsStore = new SettingsStore(storage);
        settings = preferences;
        campus = fresh;
        player = next;
        checkpoint = GameSnapshot.capture(campus, player);
    }

    /**
     * 在新游戏开始前读取用户设置，数据库不存在时保留默认值.
     *
     * <p>仅在程序启动时调用。读档时由快照恢复玩家姓名，
     * 无需重新读取或写入设置。
     */
    void loadSettings() {
        if (database.isMissing()) {
            return;
        }
        try {
            settings = settingsStore.load();
            player.rename(settings.getPlayerName());
            checkpoint = GameSnapshot.capture(campus, player);
        } catch (SQLException error) {
            printLine("Could not read settings. Using default settings.");
        }
    }

    /**
     * 获取新游戏的默认姓名和当前自动查看物品的开关状态.
     *
     * @return 当前生效的只读设置
     */
    UserSettings getSettings() {
        return settings;
    }

    /**
     * 保存新游戏的默认姓名，写入成功后为当前玩家改名.
     *
     * @param name 玩家指定的姓名
     * @throws IllegalArgumentException 如果姓名为空白或包含控制字符
     * @throws NullPointerException 如果姓名为 {@code null}
     * @throws SQLException 如果无法保存姓名
     */
    void changePlayerName(final String name) throws SQLException {
        UserSettings updated = new UserSettings(
                name, settings.isAutoLookEnabled());
        settingsStore.savePlayerName(updated.getPlayerName());
        player.rename(updated.getPlayerName());
        settings = updated;
    }

    /**
     * 保存自动查看物品的开关，写入成功后立即生效.
     *
     * <p>使用设置中的默认姓名，避免把读档后玩家的姓名写入设置。
     *
     * @param enabled 到达房间时是否自动显示物品
     * @throws SQLException 如果无法保存开关状态
     */
    void setAutoLook(final boolean enabled) throws SQLException {
        settingsStore.saveAutoLook(enabled);
        settings = new UserSettings(settings.getPlayerName(), enabled);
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
        if (snapshot.isPresent()) {
            restoreSnapshot(snapshot.get());
            checkpoint = AUTO_SLOT.equals(slot) ? snapshot.get() : null;
        }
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
     * 输入结束时直接退出循环，不执行额外命令。
     *
     * @throws IllegalStateException 如果输入读取器已关闭
     */
    public void play() {
        printWelcome();

        boolean finished = false;

        while (!finished) {
            // 提示符不包含换行符，读取命令前主动刷新输出流。
            output.print("> ");
            output.flush();

            if (!parser.hasNextCommand()) {
                output.println();
                autoSave();
                return;
            }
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
        output.println("You're a guest. For your own saves, "
                + "use 'register <account>' or 'login <account>'.");
        output.println("Pick up where you left off with 'continue'. "
                + "Type 'saves' to see all slots.");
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

    /**
     * 在移动、回退或读档成功后显示到达的房间，按设置决定是否列出物品.
     *
     * @param room 玩家实际到达的房间
     */
    void showArrival(final Room room) {
        printLine(room.getLongDescription());
        if (settings.isAutoLookEnabled()) {
            LookHandler.showItems(room, this);
        }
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

    /**
     * 使用真实终端提供的无回显口令读取方式.
     *
     * @param reader 独立口令输入
     */
    void usePasswordReader(final Supplier<char[]> reader) {
        passwordReader = Objects.requireNonNull(reader, "reader");
    }

    /**
     * 从命令之后的一行读取口令，不交给命令解析器.
     *
     * @return 口令字符，输入流结束时为 null
     */
    char[] readPassword() {
        return passwordReader.get();
    }

    /**
     * 区分账号名和可随存档恢复的角色姓名.
     *
     * @return 本地账号名，游客为 null
     */
    String getAccount() {
        return account;
    }

    /**
     * 注册成功后仍保留当前进度，由玩家决定何时登录.
     *
     * @param user 账号名
     * @param secret 口令
     * @return 成功创建时返回 true
     * @throws SQLException 如果写入账号失败
     */
    boolean register(final String user, final char[] secret)
            throws SQLException {
        return new AccountStore(guest).register(user, secret);
    }

    /**
     * 只在身份验证和目标设置读取成功后进入账号.
     *
     * @param user 账号名
     * @param secret 口令
     * @return 身份验证成功且完成切换时返回 true
     * @throws SQLException 如果数据库访问失败
     */
    boolean login(final String user, final char[] secret)
            throws SQLException {
        Optional<GameDatabase> profile =
                new AccountStore(guest).authenticate(user, secret);
        if (account != null || profile.isEmpty()) {
            return false;
        }
        switchProfile(user, profile.get());
        return true;
    }

    /**
     * 退出账号并重新进入游客模式.
     *
     * @throws SQLException 如果游客数据库无法读取
     */
    void logout() throws SQLException {
        if (account != null) {
            switchProfile(null, guest);
        }
    }

    /**
     * 先加载目标设置，再替换当前游戏，读取失败时保留原身份及进度.
     *
     * @param user 目标账号名，游客为 null
     * @param target 目标数据库
     * @throws SQLException 如果读取目标设置或保存当前进度失败
     */
    private void switchProfile(final String user, final GameDatabase target)
            throws SQLException {
        UserSettings preferences = new SettingsStore(target).load();
        if (!autoSave()) {
            throw new SQLException("Could not save progress before switch.");
        }
        startSession(user, target, preferences);
    }

    /**
     * 列出当前身份可用的手动和自动存档.
     *
     * @throws SQLException 如果存档目录读取失败
     */
    void listSaves() throws SQLException {
        Map<String, String> entries = SnapshotStore.listSaves(database);
        if (entries.isEmpty()) {
            printLine("No saved games yet. Type 'save' to mark your place.");
            return;
        }
        printLine("Saved games (UTC):");
        entries.forEach((slot, time) -> {
            String label = AUTO_SLOT.equals(slot)
                    ? "[continue]" : "load " + slot;
            printLine("- " + label + " | " + time);
        });
    }

    /**
     * 退出或切换身份前保存进度。新局未改变时不覆盖此前的自动存档.
     *
     * @return 无需保存或保存成功时返回 true
     */
    boolean autoSave() {
        try {
            GameSnapshot current = createSnapshot();
            if (!current.hasSameProgress(checkpoint)) {
                new SnapshotStore(database, AUTO_SLOT).save(current);
                checkpoint = current;
                printLine("Progress auto-saved. Type 'continue' next time.");
            }
            return true;
        } catch (SQLException | IllegalArgumentException error) {
            printLine("Auto-save failed. Progress was not written.");
            return false;
        }
    }
}
