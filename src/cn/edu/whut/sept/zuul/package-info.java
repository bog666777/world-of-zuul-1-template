/**
 * 提供以大学校园为场景的文本探险游戏 World of Zuul。
 *
 * <p>本包包含游戏启动、游戏控制、命令处理和地图管理四个部分。
 * {@link Main} 创建游戏实例并启动游戏。{@link Game} 初始化地图、记录玩家位置，
 * 并在主循环中分派命令。
 *
 * <p>{@link Parser} 读取玩家输入，借助 {@link CommandWords} 识别命令词，
 * 再将命令词和可选参数封装成 {@link Command}，交给游戏主循环处理。
 *
 * <p>每个 {@link Room} 表示校园中的一个地点，保存地点描述和各个方向的出口。
 * 玩家移动时，游戏通过当前房间的出口查找目标房间。
 *
 * @author 彭鸿伟
 * @version 0.1.0
 */
package cn.edu.whut.sept.zuul;
