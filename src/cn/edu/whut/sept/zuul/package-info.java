/**
 * 提供以大学校园为场景的文本探险游戏 World of Zuul.
 *
 * <p>{@link Main} 创建命令注册表、输入读取器及游戏实例，
 * 通过构造方法向 {@link Game} 传入运行所需的依赖对象。
 * 游戏创建 {@link Campus} 和玩家，控制主循环及显示交互信息。
 *
 * <p>{@link Parser} 使用外部传入的读取器获取玩家输入，
 * 根据共享的 {@link CommandWords} 注册表识别命令词，
 * 将命令词及可选参数封装成 {@link Command} 对象，并记录是否还有多余参数。
 *
 * <p>游戏主循环从注册表中取得对应的 {@link CommandHandler}。
 * {@link GoHandler} 处理移动请求，{@link QuitHandler} 处理主动退出请求并显示告别信息，
 * {@link HelpHandler} 显示任务目标、负重提示、存档用法、用户设置及可用命令，
 * {@link LookHandler} 显示当前位置、出口以及房间内的全部物品。
 * {@link TakeHandler} 处理拾取请求，{@link DropHandler} 处理单件、指定数量和全部物品的丢弃。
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
 * <p>{@link CampusStock} 定义同类物品的单重及数量，每件都有自己的固定标识。
 * 使用 {@code take chalk 2} 可以一次拿两支粉笔。{@link MapHandler} 显示路线，
 * {@link OpenHandler} 根据当前物品位置给出线索，开柜状态随快照一起恢复。
 *
 * <p>{@link GameSnapshot} 用固定标识记录当前位置、移动历史及各处的物品顺序，
 * 同时保存玩家姓名和负重上限。恢复前核对路线、物品归属及魔法饼干的食用状态，
 * 通过后再使用本局的房间和物品恢复进度，保留原有的出口及胜利条件。
 *
 * <p>{@link SaveHandler} 处理 {@code save} 命令，省略名称时保存到默认存档。
 * 输入 {@code save lab} 可将进度保存到名为 {@code lab} 的存档。
 * {@link LoadHandler} 处理 {@code load} 命令，省略名称时读取默认存档。
 * 输入 {@code load lab} 可恢复对应进度，并查看恢复后的房间描述及出口。
 * 两个命令通过 {@link SlotHandler} 检查存档名，参数有误时只提示用法。
 * 存档不存在、读取失败或快照校验失败时保留当前进度，玩家可继续游戏。
 *
 * <p>{@link GameDatabase} 提供 SQLite 数据库连接，在首次打开空数据库时建表。
 * 存档信息、房间清单、回退顺序及物品位置通过存档标识关联。
 * {@link SnapshotStore} 在一个事务内保存或读取整份快照。
 * 替换同一标识的存档时，其他存档及用户设置保持不变。
 * 读取时按序号还原移动历史和物品列表，保留空房间及重复经过的房间。
 *
 * <p>{@link UserSettings} 记录新游戏使用的玩家姓名及自动查看物品的开关状态。
 * {@link SettingsStore} 从用户设置表读取这两项设置，分别保存各自的修改。
 * 缺失或无效的设置项使用默认值，其他设置和游戏存档保持不变。
 * {@link NameHandler} 处理 {@code name} 命令，修改当前玩家姓名及新游戏的默认姓名。
 * {@link AutoLookHandler} 处理 {@code autolook on} 和 {@code autolook off}。
 * 开启后，移动、传送、回退或读档成功时自动显示实际到达房间中的物品。
 * {@link SettingsHandler} 处理 {@code settings} 命令，显示当前姓名、默认姓名及开关状态。
 * 读档恢复存档中的姓名，保留用户设置。
 *
 * <p>玩家输入 {@code submit} 时，{@link SubmitHandler} 调用游戏的胜利条件检查方法。
 * {@link WinCondition} 检查玩家是否在计算机管理办公室同时携带教材和实验报告。
 * 两件物品的总重量超过初始负重上限，玩家可食用魔法饼干提高负重上限。
 * 提交成功后显示胜利信息并结束游戏，提交失败时给出提示并继续等待命令。
 *
 * <p>{@link AccountHandler} 接受注册、登录和退出命令。{@link AccountStore}
 * 核对身份并查找独立的本地数据库。游客继续使用原来的设置和存档。
 * 切换身份后从正门重新开始，角色姓名和本地账号名独立。
 *
 * <p>{@link SavesHandler} 按时间列出当前身份的存档。退出、输入结束或切换身份时，
 * 游戏将发生变化的进度保存到独立的自动存档。{@link ContinueHandler} 恢复该进度。
 * 新游戏未发生变化时退出，不覆盖旧的自动存档。通关不改写已有存档。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
package cn.edu.whut.sept.zuul;
