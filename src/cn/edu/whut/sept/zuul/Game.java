package cn.edu.whut.sept.zuul;

/**
 * 控制一次 World of Zuul 游戏的运行，维护地图中的当前位置.
 *
 * <p>{@link Main} 创建游戏对象后调用 {@link #play()}。
 * 每轮循环从 {@link Parser} 取得一个 {@link Command}，
 * 再从共享的 {@link CommandWords} 注册表中查找处理器并执行命令。
 *
 * <p>地图由相互连接的 {@link Room} 对象组成。
 * 移动成功时只需更新当前房间的引用，无需重新创建房间。
 *
 * @author Michael Kölling and David J. Barnes
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
public class Game {
    /** 与命令解析器共享的注册表，用于查找处理器及列出可用命令. */
    private final CommandWords commands;

    /** 负责读取玩家输入并解析命令的解析器. */
    private final Parser parser;

    /** 玩家当前所在的房间，也是下一次查询出口的起点. */
    private Room currentRoom;

    /** 创建校园地图和命令注册表，并让解析器使用同一份注册表. */
    public Game() {
        createRooms();
        commands = new CommandWords();
        parser = new Parser(commands);
    }

    /**
     * 创建校园中的五个地点，设置各房间的出口，并将起点设在大学正门外.
     *
     * <p>正门外分别通向讲堂、计算机实验室和酒吧。
     * 计算机管理办公室通过实验室与其他地点相连。
     */
    private void createRooms() {
        // 先创建所有地点，使同一地点的各条路径都指向同一个房间对象。
        Room outside = new Room("outside the main entrance of the university");
        Room theater = new Room("in a lecture theater");
        Room pub = new Room("in the campus pub");
        Room lab = new Room("in a computing lab");
        Room office = new Room("in the computing admin office");

        // setExit 只设置单向出口，往返路径要在两个房间中分别设置。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);

        pub.setExit("east", outside);

        lab.setExit("north", outside);
        lab.setExit("east", office);

        office.setExit("west", lab);

        currentRoom = outside;
    }

    /**
     * 显示欢迎信息并启动命令处理循环.
     *
     * <p>每轮读取并执行一条命令。只有不带参数的 {@code quit} 才会结束循环，
     * 随后输出告别信息并返回调用方。
     *
     * @throws java.util.NoSuchElementException 如果等待下一条命令时标准输入已结束
     */
    public void play() {
        printWelcome();

        boolean finished = false;
        while (!finished) {
            Command command = parser.getCommand();
            // 返回值表示是否结束游戏，移动失败或命令未知时仍会继续读取输入。
            finished = processCommand(command);
        }
        System.out.println("Thank you for playing.  Good bye.");
    }

    /** 输出欢迎语、帮助提示以及起始房间的位置和可用出口. */
    private void printWelcome() {
        System.out.println();
        System.out.println("Welcome to the World of Zuul!");
        System.out.println(
                "World of Zuul is a new, incredibly boring adventure game.");
        System.out.println("Type 'help' if you need help.");
        System.out.println();
        System.out.println(currentRoom.getLongDescription());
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
            System.out.println("I don't know what you mean...");
            return false;
        }

        return handler.execute(command, this);
    }

    /**
     * 沿指定方向尝试进入相邻房间，仅在出口存在时更新玩家位置.
     *
     * @param direction 玩家指定的移动方向
     * @return 移动后所在的房间，指定方向没有出口时返回 {@code null}
     */
    Room tryMove(final String direction) {
        Room nextRoom = currentRoom.getExit(direction);
        if (nextRoom != null) {
            currentRoom = nextRoom;
        }
        return nextRoom;
    }

    /** 按注册顺序显示当前游戏支持的全部命令，供 {@link HelpHandler} 使用. */
    void showCommands() {
        commands.showAll();
    }
}
