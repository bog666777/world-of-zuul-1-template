/**
 * 提供以大学校园为场景的文本探险游戏 World of Zuul.
 *
 * <p>本包包含游戏启动、游戏控制、命令处理和地图管理四个部分。
 * {@link Main} 创建游戏实例并启动游戏。{@link Game} 初始化地图、记录玩家位置，
 * 并在主循环中分派命令。
 *
 * <p>{@link Parser} 与 {@link Game} 共享同一份 {@link CommandWords} 命令注册表。
 * 解析器根据注册表识别命令词，将命令词和可选参数封装成 {@link Command}。
 * 游戏主循环从注册表取得对应的 {@link CommandHandler} 并执行命令。
 *
 * <p>{@link GoHandler} 处理移动请求，{@link QuitHandler} 判断是否退出游戏，
 * {@link HelpHandler} 显示游戏提示，并按注册顺序列出所有可用命令。
 *
 * <p>每个 {@link Room} 表示校园中的一个地点，保存地点描述和各个方向的出口。
 * 玩家移动时，游戏通过当前房间的出口查找目标房间。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
package cn.edu.whut.sept.zuul;
