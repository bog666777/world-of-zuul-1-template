package cn.edu.whut.sept.zuul;

/**
 * World of Zuul 游戏的程序入口.
 *
 * <p>每次启动程序时，Main 都会创建一个新的 {@link Game} 实例。
 * 游戏地图和命令解析器由该实例在构造过程中初始化。
 *
 * @author 彭鸿伟
 * @version 0.1.0
 */
public final class Main {

    /** 程序通过静态方法启动，无需创建 Main 实例. */
    private Main() {
    }

    /**
     * 创建游戏对象并调用 {@link Game#play()} 启动游戏主循环.
     *
     * <p>游戏先显示欢迎信息和初始位置，再等待玩家输入命令。
     * 玩家输入不带参数的 {@code quit} 后，主循环结束，本方法随之返回。
     *
     * @param args 命令行参数，当前版本未使用
     */
    public static void main(final String[] args) {
        Game game = new Game();
        game.play();
    }
}
