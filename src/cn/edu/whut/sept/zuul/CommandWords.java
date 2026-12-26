package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 维护命令词和命令处理器之间的映射，供命令识别、分派及帮助信息共用.
 *
 * <p>{@link Parser} 查询命令词是否已注册，{@link Game} 根据同一个命令词
 * 取得对应的 {@link CommandHandler}。新增命令时，在构造方法中注册其处理器即可。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
public class CommandWords {
    /** 按注册顺序保存命令词及其对应的处理器. */
    private final Map<String, CommandHandler> handlers;

    /** 创建命令注册表，按帮助信息中的显示顺序注册内置命令. */
    public CommandWords() {
        // LinkedHashMap 保留插入顺序，帮助列表与注册顺序一致。
        handlers = new LinkedHashMap<>();
        register("go", new GoHandler());
        register("quit", new QuitHandler());
        register("help", new HelpHandler());
        register("look", new LookHandler());
        register("take", new TakeHandler());
        register("drop", new DropHandler());
        register("items", new ItemsHandler());
        register("eat", new EatHandler());
        register("back", new BackHandler());
        register("submit", new SubmitHandler());
        register("save", new SaveHandler());
        register("load", new LoadHandler());
        register("name", new NameHandler());
        register("autolook", new AutoLookHandler());
        register("settings", new SettingsHandler());
        register("map", new MapHandler());
        register("open", new OpenHandler());
        register("register", new AccountHandler());
        register("login", new AccountHandler());
        register("logout", new AccountHandler());
        register("saves", new SavesHandler());
        register("continue", new ContinueHandler());
    }

    /**
     * 将命令词与执行该命令的处理器关联起来.
     *
     * @param word 玩家输入的命令词
     * @param handler 该命令对应的处理器
     */
    private void register(final String word, final CommandHandler handler) {
        handlers.put(word, handler);
    }

    /**
     * 检查命令词是否已注册，匹配时区分大小写.
     *
     * @param word 待检查的命令词，空白行对应 {@code null}
     * @return 已注册时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isCommand(final String word) {
        return handlers.containsKey(word);
    }

    /**
     * 根据命令词查找对应的处理器.
     *
     * @param word 解析得到的命令词，未知命令对应 {@code null}
     * @return 对应的处理器，未找到时返回 {@code null}
     */
    CommandHandler getHandler(final String word) {
        return handlers.get(word);
    }

    /**
     * 按注册顺序生成当前支持的命令列表.
     *
     * <p>直接从注册表的键集合中获取命令词，
     * 新增命令后无需单独修改帮助列表。
     * 每个命令词后保留两个空格，与原有显示格式保持一致。
     *
     * @return 包含全部已注册命令词的字符串，不包含末尾换行符
     */
    public String getCommandList() {
        StringBuilder result = new StringBuilder();

        for (String word : handlers.keySet()) {
            result.append(word).append("  ");
        }

        return result.toString();
    }
}
