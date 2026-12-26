package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 对 {@link CommandWords} 类的命令注册及查询功能进行单元测试.
 *
 * <p>验证命令词与处理器之间的映射关系、未知命令的处理方式
 * 以及已注册命令的展示顺序。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
final class CommandWordsTest {

    /** 用于测试的命令注册表. */
    private final CommandWords commands;

    /** 为每个用例创建独立的命令注册表. */
    CommandWordsTest() {
        commands = new CommandWords();
    }

    /**
     * 验证已注册的命令词能够获取对应的命令处理器.
     */
    @Test
    void testRegisteredCommandHandlers() {
        Assertions.assertTrue(commands.isCommand("go"));
        Assertions.assertTrue(commands.isCommand("quit"));
        Assertions.assertTrue(commands.isCommand("help"));
        Assertions.assertTrue(commands.isCommand("look"));
        Assertions.assertTrue(commands.isCommand("take"));
        Assertions.assertTrue(commands.isCommand("drop"));
        Assertions.assertTrue(commands.isCommand("items"));
        Assertions.assertTrue(commands.isCommand("eat"));
        Assertions.assertTrue(commands.isCommand("back"));
        Assertions.assertTrue(commands.isCommand("submit"));
        Assertions.assertTrue(commands.isCommand("save"));
        Assertions.assertTrue(commands.isCommand("load"));
        Assertions.assertTrue(commands.isCommand("name"));
        Assertions.assertTrue(commands.isCommand("autolook"));
        Assertions.assertTrue(commands.isCommand("settings"));
        Assertions.assertTrue(commands.isCommand("map"));
        Assertions.assertTrue(commands.isCommand("open"));
        Assertions.assertTrue(commands.isCommand("register"));
        Assertions.assertTrue(commands.isCommand("login"));
        Assertions.assertTrue(commands.isCommand("logout"));
        Assertions.assertTrue(commands.isCommand("saves"));
        Assertions.assertTrue(commands.isCommand("continue"));

        Assertions.assertInstanceOf(
                GoHandler.class, commands.getHandler("go"));
        Assertions.assertInstanceOf(
                QuitHandler.class, commands.getHandler("quit"));
        Assertions.assertInstanceOf(
                HelpHandler.class, commands.getHandler("help"));
        Assertions.assertInstanceOf(
                LookHandler.class, commands.getHandler("look"));
        Assertions.assertInstanceOf(
                TakeHandler.class, commands.getHandler("take"));
        Assertions.assertInstanceOf(
                DropHandler.class, commands.getHandler("drop"));
        Assertions.assertInstanceOf(
                ItemsHandler.class, commands.getHandler("items"));
        Assertions.assertInstanceOf(
                EatHandler.class, commands.getHandler("eat"));
        Assertions.assertInstanceOf(
                BackHandler.class, commands.getHandler("back"));
        Assertions.assertInstanceOf(
                SubmitHandler.class, commands.getHandler("submit"));
        Assertions.assertInstanceOf(
                SaveHandler.class, commands.getHandler("save"));
        Assertions.assertInstanceOf(
                LoadHandler.class, commands.getHandler("load"));
        Assertions.assertInstanceOf(
                NameHandler.class, commands.getHandler("name"));
        Assertions.assertInstanceOf(
                AutoLookHandler.class, commands.getHandler("autolook"));
        Assertions.assertInstanceOf(
                SettingsHandler.class, commands.getHandler("settings"));
        Assertions.assertInstanceOf(
                MapHandler.class, commands.getHandler("map"));
        Assertions.assertInstanceOf(
                OpenHandler.class, commands.getHandler("open"));
        Assertions.assertInstanceOf(
                AccountHandler.class, commands.getHandler("register"));
        Assertions.assertInstanceOf(
                AccountHandler.class, commands.getHandler("login"));
        Assertions.assertInstanceOf(
                AccountHandler.class, commands.getHandler("logout"));
        Assertions.assertInstanceOf(
                SavesHandler.class, commands.getHandler("saves"));
        Assertions.assertInstanceOf(
                ContinueHandler.class, commands.getHandler("continue"));
    }

    /**
     * 验证未注册的命令词及空命令词无法获取处理器.
     */
    @Test
    void testUnknownCommand() {
        Assertions.assertFalse(commands.isCommand("unknown"));
        Assertions.assertNull(commands.getHandler("unknown"));

        Assertions.assertFalse(commands.isCommand(null));
        Assertions.assertNull(commands.getHandler(null));
    }

    /**
     * 验证命令列表的展示顺序与命令注册顺序一致.
     */
    @Test
    void testCommandListOrder() {
        String[] expected = {
            "go", "quit", "help", "look", "take",
            "drop", "items", "eat", "back", "submit", "save", "load",
            "name", "autolook", "settings",
            "map",
            "open",
            "register",
            "login",
            "logout",
            "saves",
            "continue"
        };

        String[] actual = commands.getCommandList()
                .strip().split("\\s+");

        Assertions.assertArrayEquals(expected, actual);
    }
}
