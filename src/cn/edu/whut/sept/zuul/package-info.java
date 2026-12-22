/**
 * 提供以大学校园为场景的文本探险游戏 World of Zuul.
 *
 * <p>{@link Main} 创建命令注册表、输入读取器及游戏实例，
 * 通过构造方法向 {@link Game} 传入运行所需的依赖对象。
 * 游戏创建 {@link Campus} 和玩家，控制主循环及显示交互信息。
 *
 * <p>{@link Parser} 使用外部传入的读取器获取玩家输入，
 * 根据共享的 {@link CommandWords} 注册表识别命令词，
 * 并将命令词及可选参数封装成 {@link Command} 对象。
 *
 * <p>游戏主循环从注册表中取得对应的 {@link CommandHandler}。
 * {@link GoHandler} 处理移动请求，{@link QuitHandler} 处理主动退出请求并显示告别信息，
 * {@link HelpHandler} 显示任务目标、负重提示及可用命令，
 * {@link LookHandler} 显示当前位置、出口以及房间内的全部物品。
 * {@link TakeHandler} 处理拾取请求，{@link DropHandler} 处理单件及全部物品的丢弃。
 * {@link ItemsHandler} 分别列出房间和背包中的物品及总重量，并显示玩家的负重上限。
 * {@link EatHandler} 处理食用魔法饼干的请求，显示食用结果。
 * {@link BackHandler} 处理 {@code back} 命令，回退成功后显示房间描述及出口。
 *
 * <p>各命令处理器通过游戏提供的输出方法反馈执行结果。
 * 输入来源与输出目标由调用方指定，便于在测试时提供模拟输入并获取程序输出。
 *
 * <p>校园地图为每个房间和每件初始物品分配固定标识。
 * 不同游戏用同一标识查找各自的对象，物品移动后仍保留原标识。
 * 每个 {@link Room} 表示校园中的一个地点，保存地点描述、出口及物品。
 * 每件 {@link Item} 都记录名称、描述和以克为单位的重量。
 * {@link Player} 保存玩家姓名、当前房间、移动历史及随身物品。
 * 每次成功移动时记录离开的房间，连续回退时按相反顺序逐一返回。
 * 玩家沿出口移动，拾取物品时先检查负重，丢弃的物品留在当前房间。
 * 每局游戏在讲堂、酒吧、实验室和办公室中随机选择一处放置魔法饼干。
 * 玩家使用 {@code take cookie} 拾取饼干后，可用 {@code eat cookie} 提高负重上限。
 *
 * <p>玩家从办公室向东进入 {@link TeleportRoom}，随机到达正门外、讲堂、酒吧或实验室。
 * 传送只记录出发的办公室，紧接着执行 {@code back} 可直接回到办公室。
 *
 * <p>玩家输入 {@code submit} 时，{@link SubmitHandler} 调用游戏的胜利条件检查方法。
 * {@link WinCondition} 检查玩家是否在计算机管理办公室同时携带教材和实验报告。
 * 两件物品的总重量超过初始负重上限，玩家可食用魔法饼干提高负重上限。
 * 提交成功后显示胜利信息并结束游戏，提交失败时给出提示并继续等待命令。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
package cn.edu.whut.sept.zuul;
