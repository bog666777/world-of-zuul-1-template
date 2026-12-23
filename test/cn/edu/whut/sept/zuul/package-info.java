/**
 * 提供命令处理、房间移动、物品管理、游戏胜利、存档及用户设置的测试.
 *
 * <p>使用 JUnit 5 验证统一命令注册表、命令解析、命令处理器
 * 及房间移动过程中的状态变化，同时检查房间物品存储和 {@code look} 命令。
 *
 * <p>移动历史测试检查连续回退、重复经过同一房间、改走其他路线及玩家间的隔离，
 * 并验证 {@code back} 命令的输出、参数处理及回退后的物品状态。
 *
 * <p>传送房间测试检查候选房间配置、每次进入时的目标选择及传送提示，
 * 并验证传送后的回退顺序、背包负重及重访房间时的物品状态。
 *
 * <p>背包测试检查负重边界、物品转移、清单顺序及重量统计，
 * 并核对 {@code take}、{@code drop}、{@code items} 和 {@code eat} 的执行结果。
 * 魔法饼干测试通过构造方法传入可控的随机数生成器，逐一验证各个候选房间。
 *
 * <p>胜利条件测试核对提交地点和背包中的任务物品，检查丢弃及拾回后的判定。
 * 通过模拟输入验证 {@code submit} 的失败提示、再次提交及成功后的游戏结束流程，
 * 并区分任务完成和主动退出两种结局。
 *
 * <p>{@link GameSnapshotTest} 验证快照中的集合不可修改，
 * 跨局恢复时使用本局的房间和物品，并在玩家状态发生变化前拒绝无效快照。
 *
 * <p>数据库测试通过 {@link DatabaseTestSupport} 为每个用例指定独立的临时文件。
 * {@link GameDatabaseTest} 检查首次建库、外键约束和版本兼容性。
 * {@link SnapshotStoreTest} 检查多存档隔离、记录顺序和覆盖失败后的事务回滚。
 * {@link SettingsStoreTest} 检查逐项更新设置及无效设置的处理。
 *
 * <p>{@link PersistenceCommandTest} 验证 {@code save}、{@code load}、
 * {@code name}、{@code autolook} 和 {@code settings} 的执行结果及错误提示。
 * {@link GameTest} 通过模拟多局游戏，检查读档后能否继续回退及提交任务。
 *
 * <p>测试通过构造方法传入模拟输入及内存输出流，
 * 避免依赖实际的控制台输入输出环境。
 *
 * @author 彭鸿伟
 * @version 0.8.0-SNAPSHOT
 */
package cn.edu.whut.sept.zuul;
