package cn.edu.whut.sept.zuul;

/**
 * 控制一次 World of Zuul 游戏的运行，维护地图中的当前位置。
 *
 * <p>{@link Main} 创建游戏对象后调用 {@link #play()}。
 * 每轮循环从 {@link Parser} 取得一个 {@link Command}，
 * 再根据命令词显示帮助、尝试移动或判断是否退出。
 *
 * <p>地图由相互连接的 {@link Room} 对象组成。
 * 移动成功时只需更新当前房间的引用，无需重新创建房间。
 *
 * @author Michael Kölling and David J. Barnes
 * @author 彭鸿伟
 * @version 0.1.0
 */
public class Game
{
    /** 负责读取玩家输入、解析命令并显示可用命令词的解析器。 */
    private Parser parser;

    /** 玩家当前所在的房间，也是下一次查询出口的起点。 */
    private Room currentRoom;

    /** 先创建校园地图并设置玩家的初始位置，再初始化命令解析器。 */
    public Game()
    {
        createRooms();
        parser = new Parser();
    }

    /**
     * 创建校园中的五个地点，设置各房间的出口，并将起点设在大学正门外。
     *
     * <p>正门外分别通向讲堂、计算机实验室和酒吧。
     * 计算机管理办公室通过实验室与其他地点相连。
     */
    private void createRooms()
    {
        Room outside, theater, pub, lab, office;

        // 先创建所有地点，使同一地点的各条路径都指向同一个房间对象。
        outside = new Room("outside the main entrance of the university");
        theater = new Room("in a lecture theater");
        pub = new Room("in the campus pub");
        lab = new Room("in a computing lab");
        office = new Room("in the computing admin office");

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
     * 显示欢迎信息并启动命令处理循环。
     *
     * <p>每轮读取并执行一条命令。只有不带参数的 {@code quit} 才会结束循环，
     * 随后输出告别信息并返回调用方。
     *
     * @throws java.util.NoSuchElementException 如果等待下一条命令时标准输入已结束
     */
    public void play()
    {
        printWelcome();

        boolean finished = false;
        while (! finished) {
            Command command = parser.getCommand();
            // 返回值表示是否结束游戏，移动失败或命令未知时仍会继续读取输入。
            finished = processCommand(command);
        }
        System.out.println("Thank you for playing.  Good bye.");
    }

    /** 输出欢迎语、帮助提示以及起始房间的位置和可用出口。 */
    private void printWelcome()
    {
        System.out.println();
        System.out.println("Welcome to the World of Zuul!");
        System.out.println("World of Zuul is a new, incredibly boring adventure game.");
        System.out.println("Type 'help' if you need help.");
        System.out.println();
        System.out.println(currentRoom.getLongDescription());
    }

    /**
     * 根据命令词分派本轮操作，并告知主循环是否结束游戏。
     *
     * @param command 解析器返回的命令对象，也可能表示未知命令
     * @return 玩家输入不带参数的 {@code quit} 时返回 {@code true}，其余情况返回 {@code false}
     */
    private boolean processCommand(Command command)
    {
        boolean wantToQuit = false;

        // 未知命令的命令词为 null，提前返回可避免在空引用上调用 equals。
        if(command.isUnknown()) {
            System.out.println("I don't know what you mean...");
            return false;
        }

        String commandWord = command.getCommandWord();
        if (commandWord.equals("help")) {
            printHelp();
        }
        else if (commandWord.equals("go")) {
            goRoom(command);
        }
        else if (commandWord.equals("quit")) {
            wantToQuit = quit(command);
        }
        return wantToQuit;
    }

    /** 显示游戏场景提示，并通过解析器列出当前可用的命令词。 */
    private void printHelp()
    {
        System.out.println("You are lost. You are alone. You wander");
        System.out.println("around at the university.");
        System.out.println();
        System.out.println("Your command words are:");
        parser.showCommands();
    }

    /**
     * 按照移动命令指定的方向尝试进入相邻房间。
     *
     * <p>缺少方向时提示玩家补充方向。若该方向没有出口，玩家留在原处。
     * 只有找到目标房间时，才更新位置并显示新房间的描述和出口。
     *
     * @param command 移动命令，第二个单词表示移动方向
     */
    private void goRoom(Command command)
    {
        if(!command.hasSecondWord()) {
            // 缺少方向时结束本次移动，主循环会重新读取一条完整命令。
            System.out.println("Go where?");
            return;
        }

        String direction = command.getSecondWord();

        Room nextRoom = currentRoom.getExit(direction);

        if (nextRoom == null) {
            System.out.println("There is no door!");
        }
        else {
            currentRoom = nextRoom;
            System.out.println(currentRoom.getLongDescription());
        }
    }

    /**
     * 检查退出命令是否带有多余参数。
     *
     * <p>例如，输入 {@code quit now} 会显示 {@code Quit what?}，
     * 随后继续等待下一条命令。
     *
     * @param command 玩家输入的退出命令
     * @return 命令没有第二个单词时返回 {@code true}，否则返回 {@code false}
     */
    private boolean quit(Command command)
    {
        if(command.hasSecondWord()) {
            System.out.println("Quit what?");
            return false;
        }
        else {
            return true;
        }
    }
}