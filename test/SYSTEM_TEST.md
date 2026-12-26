# World of Zuul 单人游戏系统测试用例

## 执行方法

从游戏入口启动程序，按玩家的实际操作验证完整游戏流程。只根据控制台输出、退出状态和重启后读回的进度判断结果。

- 用 JDK 17 或兼容版本运行 `cn.edu.whut.sept.zuul.Main`，运行时加载 `pom.xml` 中的 SQLite JDBC 驱动。
- 每组使用独立的空目录作为游戏工作目录，避免读写个人存档。同一组内需要重启时，保留该目录下的 `data` 文件夹。
- 默认从大学正门开始。箭头表示按顺序逐行输入，命令前不用输入提示符 `>`。除指定退出方式的场景外，检查结束后输入 `quit`。
- 记录提交号、操作系统、JDK 版本和终端代码页。按编号另行记录实际输出，每个检查点都符合预期才将该组记为通过。遇到异常时保留复现步骤和输出。

### 获取魔法饼干

需要饼干时，从正门输入 `autolook on`，按下表走完路线。第一次看到 `cookie` 时，先输入 `take cookie` 再继续移动。只拿饼干，回到正门后用 `items` 确认背包中有一块重 50 克的饼干。

| 顺序 | 目的地 | 从正门出发并返回 |
| --- | --- | --- |
| 1 | 讲堂 | `go east` → `back` |
| 2 | 酒吧 | `go west` → `back` |
| 3 | 实验室和办公室 | `go south` → `go east` → `back` → `back` |

## 启动、输入与退出

| 编号 | 测试目标 | 操作 | 预期结果 |
| --- | --- | --- | --- |
| SYS-01 | 首次启动与帮助 | 启动后输入 `help` → `settings` → `quit` | 显示任务目标和正门的东、南、西三个出口。帮助列出 22 个命令。默认姓名为 Player，自动查看关闭。退出时显示告别信息，退出码为 0。 |
| SYS-02 | 无效输入后继续游戏 | 输入空行，再输入 `east` → `go` → `go north` → `look` → `go east` → `back` → `back` | 前四次输入均有提示，位置仍为正门。向东进入讲堂后，一次回退返回正门，再次回退提示没有历史记录。 |
| SYS-03 | 结束输入 | 分三次启动，分别在首次提示符、输入空行后、执行 `take key` → `save end` 后结束输入。最后重启并执行 `load end` → `items`。 | 空行后仍可输入。三次结束输入时退出码均为 0，不显示异常堆栈或胜利信息。读档后钥匙仍在背包。 |

在 Windows 控制台中，单独一行按 Ctrl+Z 再按回车可结束输入。在 PowerShell 中，游戏进程结束后立即查看 `$LASTEXITCODE`。用 SYS-01 的主动退出作对照。

## 校园探索与物品管理

| 编号 | 测试目标 | 操作 | 预期结果 |
| --- | --- | --- | --- |
| SYS-04 | 连续移动与回退 | `go south` → `go east` → `go north` → `back` → `back` | 从实验室进入办公室，向北移动失败。两次回退依次到达实验室和正门。 |
| SYS-05 | 拾取、丢弃和重量统计 | `look` → `take map` → `take key` → `items` → `drop key` → `items` → `drop all` → `items` | 地图重 20 克，钥匙重 35 克。三次检查背包总重依次为 55、20、0 克。加上重 180 克的伞，房间和背包合计始终为 235 克。 |
| SYS-06 | 达到和超过负重上限 | 拿到饼干后不吃，执行 `go east` → `take book` → `back` → `items` → `take map` → `items` | 拾取教材后恰好达到 700 克。再拿地图会超重，地图仍在正门，背包保持 700 克。 |
| SYS-07 | 食用饼干与提高负重上限 | 拿到饼干后执行 `eat cookie` → `items` → `eat cookie` → `go east` → `take book` → `back` → `go south` → `take report` → `items` | 第一次食用后饼干消失，上限升至 1000 克。第二次食用失败，上限不变。教材和报告共重 730 克，可同时携带。 |
| SYS-08 | 随机传送与回退 | `take key` → `go south` → `go east` → `go east` → `items` → `back` → `back` | 有传送提示，落点为正门、讲堂、酒吧或实验室，钥匙仍在背包。回退依次到达办公室和实验室。记录实际落点。 |

### SYS-09 命令参数数量

下表每行从新游戏开始。带多余参数的操作应给出提示并保持原有状态。随后输入正常命令，检查游戏能否继续。

| 准备操作 | 待测输入 | 后续操作及预期结果 |
| --- | --- | --- |
| 留在正门 | `go east now` | `look` 显示正门，`back` 提示没有历史记录。 |
| 留在正门 | `take map and key` | `items` 显示地图和钥匙都在正门，背包为空。 |
| `take map` → `take key` | `drop all except key` | `items` 显示两件物品仍在背包。执行 `drop all` 后背包才为空。 |
| 拿到饼干，暂不食用 | `eat cookie later` | `items` 显示饼干仍在背包，上限为 700 克。执行 `eat cookie` 后上限才升至 1000 克。 |
| `save one` → `go west` | `save one two` | `load one` 回到正门。 |
| `go east` | `back now` | `look` 显示讲堂，`back` 返回正门。 |
| 留在正门 | `quit now` | 仍可执行 `look`，输入 `quit` 后正常退出。 |

## 游戏目标与通关

| 编号 | 测试目标 | 操作 | 预期结果 |
| --- | --- | --- | --- |
| SYS-10 | 提交失败后继续探索 | `submit` → `go south` → `go east` → `submit` → `back` → `take report` → `go east` → `submit` → `items` | 依次提示地点错误、缺少两件物品、缺少教材。报告保留在背包，游戏继续。 |
| SYS-11 | 存档后继续通关 | 拿到饼干后执行 `eat cookie` → `go east` → `take book` → `back` → `go south` → `take report` → `save trip` → `quit`。重启后执行 `load trip` → `items` → `go east` → `submit`。 | 读档回到实验室，背包总重 730 克，上限 1000 克。在办公室提交后获胜，游戏结束，不显示主动退出的告别信息。 |

## 存档与用户设置

| 编号 | 测试目标 | 操作 | 预期结果 |
| --- | --- | --- | --- |
| SYS-12 | 默认存档与同名覆盖 | `save` → `go east` → `save day1` → `back` → `go west` → `save day1` → `load` → `load day1` → `back` | 默认存档恢复正门的进度。day1 恢复最近保存的酒吧进度，回退返回正门。 |
| SYS-13 | 读档失败时保留进度 | `take key` → `go south` → `load missing` → `look` → `items` → `back` | 提示存档不存在。玩家仍在实验室，钥匙仍在背包，回退可返回正门。 |
| SYS-14 | 用户设置与存档相互独立 | `name Lin` → `save old` → `name Bo` → `autolook on` → `quit`。重启后执行 `settings` → `load old` → `settings` → `go east` → `autolook off` → `back`。 | 重启时姓名为 Bo，自动查看开启。读档后当前姓名为 Lin，新游戏默认姓名仍为 Bo。读档和进入讲堂时自动列出物品，关闭后回退不再自动列出。 |

### SYS-15 中文姓名与多存档

分别在 Windows 代码页 936 和 65001 的控制台中执行以下步骤。两种环境使用不同的空目录，每次重启沿用本组目录和代码页。

1. 输入 `name 小林` → `save 春天` → `go west` → `save 秋天` → `quit`。
2. 重启后输入 `settings` → `load 春天` → `load 秋天`。
3. 检查姓名和存档名能否正确显示。两次读档应依次回到正门和酒吧，不同名称的存档互不覆盖。

### SYS-16 从剪贴板粘贴名称

在 UTF-8 终端输入 `name Lin` → `save A` → `go east`。使用下表中的实际字符，记录结果时用码点注明。可在 PowerShell 中用 `[char]0x00A0` 和 `[char]0x200B` 生成这两个字符。

| 输入内容 | 预期结果 |
| --- | --- |
| 在 `name` 和分隔空格后粘贴一个不换行空格（U+00A0） | 提示姓名无效，执行 `settings` 后当前姓名和默认姓名均为 Lin。 |
| 在 `save A` 末尾粘贴一个不换行空格（U+00A0） | 提示存档名无效，玩家仍在讲堂。 |
| 在 `save A` 末尾粘贴一个零宽空格（U+200B） | 提示存档名无效，玩家仍在讲堂。 |

用同样的两个后缀分别尝试读档，均应提示名称无效并停留在讲堂。最后输入 `load A`，应回到正门。

## 校园地图、储物柜与数量

| 编号 | 操作 | 预期结果 |
| --- | --- | --- |
| SYS-17 | `map` → `take map` → `go east` → `map` → `back` → `map` → `drop map` → `map` | 只有携带地图时显示路线，两次位置依次是讲堂和正门。 |
| SYS-18 | `go west` → `open locker` → `back` → `take key` → `go west` → `open locker` → `drop key` → `save bar`，重启后 `load bar` → `open locker` | 第一次提示需要钥匙，第二次指出饼干所在房间。读档后不带钥匙也能再次查看。去提示的房间核对饼干。 |
| SYS-19 | `go east` → `take chalk 3` → `drop chalk 2` → `take chalk 0` → `take chalk 3` → `drop all 2` → `save split`，重启后 `load split` → `items` | 三条错误命令均不改变库存。房间两支粉笔共 10 克，背包一支重 5 克。 |
| SYS-20 | 用 1.0.0 在独立目录取得并吃掉饼干，带着钥匙在讲堂 `save old`。改用新版 `load old` → `items` → `take chalk` → `save old`，重启再读档。 | 位置、钥匙及 1000 克上限保留。初次有三支粉笔，重存后房间两支、背包一支，不会重复添加。 |

## 本地账号

每组使用临时口令。每次输入 `register` 或 `login` 并看到口令提示后，单独在下一行输入口令。切勿在日志里记录实际口令。

| 编号 | 操作 | 预期结果 |
| --- | --- | --- |
| SYS-21 | `register 小林`，重复注册并换一个口令。依次用新口令和原口令登录，输入 `settings`。 | 重复注册失败，新口令不能登录，原口令可登录，账号为小林。 |
| SYS-22 | 游客在正门 `name GuestOne` → `save day`，注册并登录 A，`name Alpha` → `go east` → `save day` → `logout` → `settings` → `load day`。重启后登录 A，再读 day。 | 游客仍叫 GuestOne 且在正门，A 仍叫 Alpha 且在讲堂。 |
| SYS-23 | 注册 A 和 B。登录 A，`take key` → `go south` → `autolook on` → `save`，退出账号后登录 B，`load` → `settings` → `items` → `go west` → `save`。分别登录两个账号读档。 | B 首次没有存档，背包为空且自动查看关闭。重启后 A 在实验室并持有钥匙，B 在酒吧。 |
| SYS-24 | `take map` → `go east` → `register ../bad` → `login A extra`，尝试登录不存在的账号，然后 `map` → `back` → `map`。在注册口令提示时结束输入。 | 无效输入不改变位置，依次显示讲堂、正门，口令输入结束时正常退出。 |

## 自动存档与继续游戏

| 编号 | 操作 | 预期结果 |
| --- | --- | --- |
| SYS-25 | `save` → `go west` → `save auto` → `back` → `go south` → `quit`，重启后 `saves` → `continue` → `load auto` → `load`。 | 三条记录均标明 UTC 时间。自动档、手动 auto 和默认档分别恢复实验室、酒吧、正门。 |
| SYS-26 | `go east` → `take chalk 2` 后结束输入。重启后只看 `saves` 并退出。再次启动，`continue` → `items` → `back`。 | 只读操作未覆盖进度，仍在讲堂，背包两支粉笔共 10 克，回退到正门。 |
| SYS-27 | 注册 A。游客 `go west`，登录 A，`go east` → `take book` → `logout` → `continue`。重启后登录 A 并 `continue` → `items`。 | 游客恢复到酒吧。A 恢复到讲堂，背包有 650 克教材。 |
| SYS-28 | `take key` → `go west` → `open locker` → `drop key` → `quit`。重启执行 `continue now` → `continue` → `open locker` → `items`。 | 拒绝多余参数，续玩后钥匙在酒吧，背包为空，柜子仍能查看。 |
| SYS-29 | 在正门输入 `go west` → `quit`。新开一局，按 SYS-11 的方法集齐物品并直接通关，中途不退出。再重启并 `continue`。 | 获胜后正常结束，上一次自动存档仍能回到酒吧。 |
