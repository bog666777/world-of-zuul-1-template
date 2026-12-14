# World of Zuul 实践报告

## 原版运行验证

使用 JDK 23.0.2 运行样例工程，原版基线为 `9c68839`。

启动命令为 `java .\src\cn\edu\whut\sept\zuul\Main.java`。

| 验证操作 | 实际结果 |
| --- | --- |
| `help` | 显示原版支持的三个命令：`go`、`quit`、`help`。 |
| `go east` | 从大学正门外进入讲堂，讲堂显示西侧出口。 |
| `quit` | 游戏输出告别信息，正常退出游戏。 |

## 原版代码结构及部件组成

### 1. 工程总体结构

World of Zuul 是一个基于 Java 语言开发的文本交互式探险游戏。原版工程采用单包结构，所有 Java 源文件均位于 `cn.edu.whut.sept.zuul` 包下，共包含六个类。

#### 1.1 工程目录结构

样例工程的目录结构如下。

```text
world-of-zuul-1-template/
├── .github/
│   └── workflows/
│       └── linter.yml              # 代码规范检查工作流
├── src/
│   └── cn/edu/whut/sept/zuul/
│       ├── Main.java               # 程序入口
│       ├── Game.java               # 游戏控制
│       ├── Parser.java             # 输入解析
│       ├── CommandWords.java       # 命令词管理
│       ├── Command.java            # 命令封装
│       └── Room.java               # 房间及出口管理
├── .gitignore                      # Git 文件忽略规则
└── README.md                       # 工程说明及实训要求
```

其中，`src` 为工程的源代码根目录，包含游戏的全部业务逻辑。`.github/workflows` 目录存放自动化工作流配置文件，`.gitignore` 文件用于指定版本管理过程中需要忽略的文件及目录。

#### 1.2 工程功能组成

根据各个类在程序运行过程中承担的职责，可以将原版工程划分为以下四个功能部分。

| 功能部分 | 包含的类 | 主要职责 |
| --- | --- | --- |
| 程序入口 | `Main` | 创建游戏对象，启动游戏 |
| 游戏控制 | `Game` | 初始化游戏环境，控制主循环，分派命令并管理游戏状态 |
| 命令处理 | `Parser`、`CommandWords`、`Command` | 读取玩家输入，校验命令词，封装命令及参数 |
| 地图管理 | `Room` | 存储房间描述及出口信息，维护房间之间的连接关系 |

各个功能部分通过对象之间的引用和方法调用进行协作。`Main` 负责启动程序，`Game` 作为游戏的控制中心，通过 `Parser` 获取解析后的 `Command` 对象，并根据命令内容执行相应操作。游戏地图由多个 `Room` 对象及其出口关系构成，`Game` 通过维护当前房间的引用记录玩家所在的位置。
