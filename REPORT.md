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

### 2. 各部件组成及职责

#### 2.1 程序入口（Main）

`Main` 是整个工程的程序入口类，包含静态方法 `main(String[] args)`，负责创建游戏对象并启动游戏。

程序启动时，`main()` 方法首先通过 `new Game()` 创建游戏对象，由 `Game` 的构造方法完成游戏环境的初始化。随后调用 `game.play()`，进入游戏主循环。

`Main` 将具体的游戏逻辑交由 `Game` 处理，实现了程序入口与游戏控制逻辑的分离。

#### 2.2 游戏控制（Game）

`Game` 是整个游戏的核心控制类，负责游戏环境初始化、游戏流程控制、命令分派以及玩家当前位置的管理。

**（1）成员变量**

| 成员变量 | 数据类型 | 作用 |
| --- | --- | --- |
| `parser` | `Parser` | 获取解析后的玩家输入命令 |
| `currentRoom` | `Room` | 记录玩家当前所在的房间 |

**（2）主要方法**

| 方法 | 功能 |
| --- | --- |
| `Game()` | 初始化游戏地图并创建命令解析器 |
| `createRooms()` | 创建房间并建立房间之间的连接关系 |
| `play()` | 控制游戏主循环 |
| `printWelcome()` | 输出欢迎信息及初始房间信息 |
| `processCommand()` | 判断并分派玩家输入的命令 |
| `printHelp()` | 输出游戏帮助信息及可用命令列表 |
| `goRoom()` | 处理房间移动并更新玩家当前位置 |
| `quit()` | 判断是否满足游戏退出条件 |

**（3）核心实现逻辑**

- **游戏初始化**

  `Game` 的构造方法首先调用 `createRooms()`，创建大学正门外、讲堂、校园酒吧、计算机实验室和管理办公室五个房间对象，通过 `setExit()` 设置各个房间之间的连接关系，并将 `currentRoom` 初始化为 `outside`。随后创建 `Parser` 对象，为接收玩家输入做好准备。

- **主循环控制**

  `play()` 方法首先调用 `printWelcome()` 输出欢迎信息，随后通过 `while` 循环持续获取并处理玩家输入。局部变量 `finished` 用于控制循环的结束，其值由 `processCommand()` 的返回结果决定。

- **命令分派**

  `processCommand()` 首先调用 `isUnknown()` 判断命令是否有效。对于有效命令，通过 `getCommandWord()` 获取命令词，并采用 `if-else` 条件分支调用相应的处理方法，分别完成帮助信息显示、房间移动和游戏退出操作。

- **位置管理**

  `goRoom()` 方法通过 `getSecondWord()` 获取移动方向，调用当前房间的 `getExit()` 查询目标房间。若目标房间存在，则更新 `currentRoom` 并输出新房间的信息。若缺少方向参数或指定方向不存在出口，则输出相应提示，保持当前位置不变。

#### 2.3 输入解析（Parser）

`Parser` 负责接收玩家在终端输入的文本，将其解析为命令词和参数，并通过命令词校验生成相应的 `Command` 对象，供 `Game` 类进行后续处理。

**（1）成员变量**

| 成员变量 | 数据类型 | 作用 |
| --- | --- | --- |
| `commands` | `CommandWords` | 提供命令词合法性校验及命令列表查询功能 |
| `reader` | `Scanner` | 读取玩家在终端输入的文本 |

**（2）主要方法**

| 方法 | 功能 |
| --- | --- |
| `Parser()` | 初始化命令词管理对象及输入读取器 |
| `getCommand()` | 读取并解析玩家输入，生成命令对象 |
| `showCommands()` | 调用命令词管理对象输出可用命令列表 |

**（3）核心实现逻辑**

在构造方法中，`Parser` 创建一个 `CommandWords` 对象，并通过 `new Scanner(System.in)` 创建输入读取器。

`getCommand()` 是该类的核心方法，其处理过程主要分为以下三个步骤。

1. **读取输入。** 通过 `reader.nextLine()` 获取玩家输入的一整行文本。
2. **切分字符串。** 创建临时的 `Scanner` 对象 `tokenizer`，按照空白字符切分输入内容，依次提取前两个单词，分别存入 `word1` 和 `word2`，作为命令词和可选参数。
3. **校验并封装命令。** 调用 `commands.isCommand(word1)` 判断命令词是否合法。若合法，则通过 `new Command(word1, word2)` 创建命令对象。若不合法，则将命令词设置为 `null`，通过 `new Command(null, word2)` 创建未知命令对象。

原版解析器最多提取两个单词，超出部分会被忽略，因此当前的命令结构仅支持一个命令词和一个可选参数。

#### 2.4 命令词管理（CommandWords）

`CommandWords` 负责集中存储游戏支持的命令词，并提供命令词合法性校验及命令列表输出功能。

**（1）成员变量**

| 成员变量 | 数据类型 | 作用 |
| --- | --- | --- |
| `validCommands` | `String[]` | 保存游戏支持的全部命令词 |

`validCommands` 使用 `private static final` 修饰，原版中存储了 `go`、`quit` 和 `help` 三个命令词。该数组由所有 `CommandWords` 实例共享。

**（2）主要方法**

| 方法 | 功能 |
| --- | --- |
| `CommandWords()` | 提供无参构造方法，无额外初始化操作 |
| `isCommand(String aString)` | 判断传入的字符串是否为合法命令词 |
| `showAll()` | 输出当前支持的全部命令词 |

**（3）核心实现逻辑**

`isCommand()` 方法通过 `for` 循环遍历 `validCommands` 数组，使用 `equals()` 方法逐一比较数组元素与传入的字符串。若找到匹配项，则立即返回 `true`，遍历结束后仍未找到匹配项则返回 `false`。

`showAll()` 方法采用增强型 `for` 循环遍历数组，并依次输出所有命令词。当玩家执行帮助命令时，`Game` 通过 `Parser.showCommands()` 间接调用该方法，获取当前可用的命令列表。

#### 2.5 命令封装（Command）

`Command` 用于封装经过解析的玩家输入，将命令词及其参数保存在同一个对象中，作为 `Parser` 与 `Game` 之间传递命令信息的载体。

**（1）成员变量**

| 成员变量 | 数据类型 | 作用 |
| --- | --- | --- |
| `commandWord` | `String` | 保存命令词 |
| `secondWord` | `String` | 保存命令附带的参数 |

**（2）主要方法**

| 方法 | 功能 |
| --- | --- |
| `Command(String firstWord, String secondWord)` | 初始化命令词及其参数 |
| `getCommandWord()` | 获取命令词 |
| `getSecondWord()` | 获取命令参数 |
| `isUnknown()` | 判断当前命令是否为未知命令 |
| `hasSecondWord()` | 判断当前命令是否包含参数 |

**（3）核心实现逻辑**

`Command` 的构造方法接收两个字符串参数，分别赋值给 `commandWord` 和 `secondWord`。当输入的命令词无法识别时，`commandWord` 的值为 `null`。当玩家未提供第二个单词时，`secondWord` 的值为 `null`。

`isUnknown()` 方法通过判断 `commandWord` 是否为 `null` 来识别未知命令，`hasSecondWord()` 方法通过判断 `secondWord` 是否为 `null` 来确定命令是否附带参数。

`Game` 在处理命令时，通过上述方法获取命令信息并判断参数情况。例如，`goRoom()` 需要检查玩家是否提供移动方向，而 `quit()` 需要检查退出命令是否附带多余参数。

#### 2.6 房间管理（Room）

`Room` 是游戏中用于表示房间的实体类，负责存储房间的描述信息及出口信息。每个 `Room` 对象代表地图中的一个独立地点，多个房间对象通过出口建立连接，共同构成游戏地图。

**（1）成员变量**

| 成员变量 | 数据类型 | 作用 |
| --- | --- | --- |
| `description` | `String` | 保存当前房间的描述信息 |
| `exits` | `HashMap<String, Room>` | 保存出口方向与相邻房间之间的映射关系 |

**（2）主要方法**

| 方法 | 功能 |
| --- | --- |
| `Room(String description)` | 初始化房间描述及出口集合 |
| `setExit(String direction, Room neighbor)` | 设置指定方向的出口及其对应的相邻房间 |
| `getShortDescription()` | 获取当前房间的简短描述 |
| `getLongDescription()` | 获取包含房间描述及出口列表的完整信息 |
| `getExitString()` | 遍历出口集合，生成出口信息字符串 |
| `getExit(String direction)` | 根据指定方向查找并返回相邻房间 |

**（3）核心实现逻辑**

- **房间初始化**

  `Room` 的构造方法接收一个字符串参数，用于初始化成员变量 `description`，同时创建一个空的 `HashMap` 对象，用于存储后续设置的房间出口信息。

- **出口存储与房间连接**

  `Room` 使用 `HashMap<String, Room>` 存储出口信息，其中键（Key）为表示方向的字符串，值（Value）为该方向所连接的房间对象。`setExit()` 方法通过调用 `exits.put(direction, neighbor)` 建立方向与相邻房间之间的映射关系。

  每次调用 `setExit()` 只建立一个方向的连接，因此两个房间之间若需要实现双向通行，则需要分别设置两个房间对应方向的出口。采用这种存储方式可以灵活地增加出口方向及数量，无需为每个方向单独定义成员变量。

- **出口查询与房间移动**

  `getExit()` 方法通过 `exits.get(direction)` 查询指定方向对应的房间对象。当该方向存在出口时，返回相邻房间对象，否则返回 `null`。`Game` 类中的 `goRoom()` 方法根据查询结果判断能否完成移动，并负责更新玩家当前所在的房间。

- **房间信息获取**

  `getShortDescription()` 方法直接返回房间描述。`getLongDescription()` 方法在房间描述的基础上调用私有方法 `getExitString()`，生成包含当前房间描述及所有可用出口的完整信息。

  `getExitString()` 方法通过 `exits.keySet()` 获取所有出口方向组成的集合，并采用增强型 `for` 循环遍历该集合，将各个方向依次拼接成字符串返回。

### 3. 类间协作与程序运行流程

原版工程中的六个类通过对象创建、方法调用及参数传递完成协作。整个程序以 `Game` 类为控制中心，围绕游戏初始化、命令解析与分派、房间移动以及游戏退出四个主要过程展开。

#### 3.1 游戏初始化

程序从 `Main` 类的 `main()` 方法开始执行，首先创建 `Game` 对象，随后进入游戏初始化阶段。

1. `Game` 的构造方法调用 `createRooms()`，创建五个 `Room` 对象。
2. 通过各个房间对象的 `setExit()` 方法建立房间之间的连接关系，完成游戏地图的构建。
3. 将 `currentRoom` 指向初始房间 `outside`，确定玩家的初始位置。
4. 创建 `Parser` 对象，并在其构造方法中完成 `CommandWords` 对象和输入读取器的初始化。
5. `Main` 调用 `game.play()`，输出欢迎信息及初始房间信息，进入游戏主循环。

#### 3.2 命令解析与分派

游戏进入主循环后，`Game` 通过 `Parser` 获取玩家输入的命令，并根据解析结果执行相应操作。

1. `Game.play()` 调用 `Parser.getCommand()`，等待玩家输入。
2. `Parser` 读取输入文本，提取命令词和可选参数，并调用 `CommandWords.isCommand()` 判断命令词是否合法。
3. `Parser` 根据校验结果创建 `Command` 对象，将解析后的命令信息返回给 `Game`。
4. `Game` 将获得的 `Command` 对象传递给 `processCommand()` 方法，完成命令识别与分派。

原版工程中各命令对应的处理关系如下。

| 命令 | 处理方法 | 执行内容 |
| --- | --- | --- |
| `help` | `printHelp()` | 显示帮助信息及可用命令列表 |
| `go` | `goRoom()` | 根据指定方向执行房间移动 |
| `quit` | `quit()` | 判断是否满足退出条件 |
| 未知命令 | `processCommand()` | 输出错误提示并继续主循环 |

在这一过程中，`Parser` 负责输入解析，`CommandWords` 负责命令词校验，`Command` 负责保存和传递命令信息，最终由 `Game` 完成命令的分派与执行。

#### 3.3 房间移动与状态更新

房间移动主要由 `Game`、`Command` 和 `Room` 三个类共同完成。

当 `Game` 识别到移动命令后，调用 `goRoom()` 方法进行处理。该方法首先通过 `Command.hasSecondWord()` 判断是否提供移动方向。若未提供方向参数，则直接提示玩家输入移动方向，并结束本次移动操作。若已提供，则通过 `getSecondWord()` 获取方向参数。

`Game` 将方向参数传递给当前房间的 `getExit()` 方法，由 `Room` 在出口映射中查找对应的目标房间。

根据查询结果，程序执行不同的处理操作。

- 若目标房间存在，则将 `currentRoom` 更新为目标房间，并调用 `getLongDescription()` 获取新房间的描述及出口信息。
- 若目标房间不存在，则输出提示信息，保持玩家当前位置不变。

整个移动过程中，`Room` 负责维护房间之间的连接关系，`Game` 负责判断移动结果以及更新玩家的位置状态。

#### 3.4 游戏退出

游戏主循环由 `play()` 方法中的布尔变量 `finished` 控制，其初始值为 `false`。

当玩家输入退出命令时，`processCommand()` 调用 `quit()` 方法，由 `quit()` 方法通过 `command.hasSecondWord()` 判断退出命令是否包含额外参数。

- 若命令包含额外参数，则输出提示信息并返回 `false`，游戏继续运行。
- 若命令不包含额外参数，则返回 `true`，由 `processCommand()` 将该结果传递给 `play()` 方法。

当 `finished` 的值变为 `true` 时，主循环结束，程序输出告别信息，游戏正常退出。

### 4. 样例的 UML 类图

```mermaid
---
config:
  theme: base
  flowchart:
    curve: linear
  htmlLabels: false
  fontFamily: "Segoe UI, Arial, sans-serif"
  themeVariables:
    fontSize: "16px"
    background: "#FFFFFF"
    primaryColor: "#FFFFFF"
    primaryTextColor: "#000000"
    primaryBorderColor: "#000000"
    secondaryColor: "#FFFFFF"
    tertiaryColor: "#FFFFFF"
    lineColor: "#000000"
    textColor: "#000000"
    edgeLabelBackground: "#FFFFFF"
  themeCSS: |
    text, tspan {font-family: "Segoe UI", Arial, sans-serif;}
    .label-group .text-inner-tspan {font-weight: 700; fill: #000000;}
    .edgeTerminals .text-inner-tspan {font-weight: 600; fill: #000000;}
    .edgeTerminals {font-size: 15px !important;}
    .edge-pattern-dashed {stroke-dasharray: 6 4 !important;}
    .relation {stroke-width: 1.4px !important;}
---
classDiagram
    direction TB

    class Main {
        + main(args : String[]) void$
    }

    class Game {
        - parser : Parser
        - currentRoom : Room
        + Game()
        + play() void
        - createRooms() void
        - printWelcome() void
        - processCommand(command : Command) boolean
        - printHelp() void
        - goRoom(command : Command) void
        - quit(command : Command) boolean
    }

    class Room {
        - description : String
        - exits : HashMap~String, Room~
        + Room(description : String)
        + setExit(direction : String, neighbor : Room) void
        + getShortDescription() String
        + getLongDescription() String
        + getExit(direction : String) Room
        - getExitString() String
    }

    class Parser {
        - commands : CommandWords
        - reader : Scanner
        + Parser()
        + getCommand() Command
        + showCommands() void
    }

    class Command {
        - commandWord : String
        - secondWord : String
        + Command(firstWord : String, secondWord : String)
        + getCommandWord() String
        + getSecondWord() String
        + isUnknown() boolean
        + hasSecondWord() boolean
    }

    class CommandWords {
        - validCommands : String[]$
        + CommandWords()
        + isCommand(aString : String) boolean
        + showAll() void
    }

    Main ..> Game
    Game --> "1" Room
    Parser "1" <-- Game
    Game ..> Command
    Parser --> "1" CommandWords
    Parser ..> Command
    Room "0..*" <-- "0..*" Room
```

## 样例工程的代码标注与规范检查

### 1. 代码标注

本次代码标注参考了 [Oracle 的 Javadoc 文档注释规范（JDK 23）](https://docs.oracle.com/en/java/javase/23/docs/specs/javadoc/doc-comment-spec.html) 和样例工程中 `Game` 类的注释示例。在 `package-info.java` 中说明了包的功能及六个类之间的协作关系，在各类源文件中分别说明了类的职责、成员变量的含义、构造方法的初始化过程及普通方法的功能。

方法注释按需使用 `@param`、`@return` 和 `@throws` 分别说明参数、返回值和可能抛出的异常。关键代码片段和语句使用 `//` 注释说明设计意图。例如，`Parser.getCommand()` 中的注释解释了按行分词的原因。当玩家只输入 `go` 时，解析器只在当前行内取词，避免将下一行的命令误读为移动方向。

### 2. 代码风格检查与修正

创建合并请求后，GitHub Actions 运行了样例工程预置的 `Lint Code Base` 工作流。该工作流通过 Super-Linter 调用 [Checkstyle](https://checkstyle.org/) 对本次变更涉及的 7 个 Java 源文件进行静态检查。

首次检查共发现 108 条代码规范问题，涉及 14 项检查规则。其中 42 条与 Javadoc 注释的首句标点有关，其余 66 条来自样例工程原有代码。

| 问题类型 | 检查规则 | 具体表现 | 数量（条） |
| --- | --- | --- | ---: |
| 注释首句标点 | `JavadocStyle` | 当前规则未将中文句号 `。` 识别为首句结束标点 | 42 |
| 左大括号位置 | `LeftCurly` | 类或方法声明后的左大括号单独占一行 | 30 |
| 形参修饰符 | `FinalParameters` | 构造方法或普通方法的形参缺少 `final` 修饰符 | 11 |
| 关键字后的空格 | `WhitespaceAfter` | `if`、`for` 与左括号之间缺少空格 | 10 |
| 右大括号位置 | `RightCurly` | 右大括号与后续的 `else` 或 `else if` 分行书写 | 5 |
| 形参与成员变量重名 | `HiddenField` | `Command` 和 `Room` 的构造方法中存在与成员变量同名的形参 | 2 |
| 常量命名 | `ConstantName` | `validCommands` 未按规则采用大写字母和下划线命名 | 1 |
| 条件分支缺少大括号 | `NeedBraces` | `isCommand()` 中的 `if` 分支未使用大括号 | 1 |
| 变量声明 | `MultipleVariableDeclarations` | `createRooms()` 在同一条语句中声明了五个房间变量 | 1 |
| 运算符后的空格 | `NoWhitespaceAfter` | `! finished` 中的逻辑非运算符后多了一个空格 | 1 |
| 代码行过长 | `LineLength` | `printWelcome()` 中一行代码长 88 个字符，超过了 80 个字符的限制 | 1 |
| 构造方法可见性 | `HideUtilityClassConstructor` | 仅提供静态入口的 `Main` 类保留了隐式的公共构造方法 | 1 |
| 行尾空格 | `RegexpSingleline` | `Parser.java` 中一条赋值语句的行尾存在多余空格 | 1 |
| 文件末尾换行 | `NewlineAtEndOfFile` | `Game.java` 文件末尾缺少换行符 | 1 |
| **合计** | | | **108** |

以上 108 条问题均已按项目采用的 Checkstyle 规则修正。本地复查未发现违规项，GitHub Actions 中由 `push` 和 `pull_request` 触发的两项检查也均已通过。

## 样例工程的设计分析与重构

### 1. 基于 PMD 的静态代码分析

完成样例工程的代码标注及规范检查后，为进一步了解现有代码在功能设计、资源管理及运行效率等方面可能存在的问题，使用 [PMD](https://pmd.github.io/) 对样例工程进行静态代码分析。

PMD 是一款开源的静态代码分析工具，能够通过预定义的检查规则分析源代码，发现潜在的程序缺陷、不合理的设计及可以改进的编程方式。

本次使用 PMD 7.30.0 对 `v0.1.0` 版本中 `src` 目录下的全部 7 个 Java 源文件进行检查，参考 [PMD 官方 Java 检查规则](https://docs.pmd-code.org/latest/pmd_rules_java.html)，选取以下四类规则进行分析。

| 检查类别 | 规则名称 | 检查内容 |
|---|---|---|
| 代码设计 | Design | 类与方法的设计、代码复杂度及结构合理性 |
| 最佳实践 | Best Practices | 变量声明、集合使用及常见编程习惯 |
| 易错代码 | Error-prone | 潜在的程序错误及资源管理问题 |
| 性能优化 | Performance | 对象创建、字符串处理及其他可能影响运行效率的操作 |

静态代码分析结果如下图所示。

![PMD 静态代码分析结果](img/analysis/pmd-analysis.png)

本次检查共发现 34 条警告，涉及 `Command`、`CommandWords`、`Game`、`Parser` 和 `Room` 五个类。根据警告的具体内容，将其归纳为以下 8 类。

| 问题类型 | 涉及的类 | 数量（条） |
|---|---|---:|
| 直接使用标准输出流 | `CommandWords`、`Game`、`Parser` | 19 |
| 成员变量可以声明为 `final` | `Command`、`Game`、`Parser`、`Room` | 7 |
| 字符串比较时未将字面量置于前方 | `Game` | 3 |
| 普通循环可以替换为增强型循环 | `CommandWords` | 1 |
| 创建输入读取器时未显式指定字符集 | `Parser` | 1 |
| Scanner 对象使用后未关闭 | `Parser` | 1 |
| 使用具体实现类型声明集合变量 | `Room` | 1 |
| 循环中使用 `+=` 拼接字符串 | `Room` | 1 |
| **合计** | | **34** |

### 2. 关键问题分析

结合 PMD 的检查结果及样例工程的实际运行方式，对其中具有代表性的问题进行分析。

#### （1）成员变量的可变性约束不足

`Command` 类中的 `commandWord` 和 `secondWord` 在构造方法中完成赋值后，其值在对象的生命周期内不会发生变化。`Game` 类中的 `parser`、`Parser` 类中的 `commands` 和 `reader`，以及 `Room` 类中的 `description` 和 `exits` 也存在类似情况。

这些成员变量均可使用 `final` 修饰，明确其初始化后不再被重新赋值的设计意图，避免后续维护过程中发生意外修改。对于 `exits` 这样的引用类型变量，使用 `final` 修饰后仍然可以维护集合中的出口信息。

#### （2）集合变量与具体实现类耦合

`Room` 类使用 `HashMap<String, Room>` 声明成员变量 `exits`，用于保存出口方向与相邻房间之间的映射关系。

从实际使用情况来看，房间出口的管理主要依赖映射的存储、查询及键集合获取等操作，这些操作均由 `Map` 接口提供。直接使用具体实现类声明成员变量增加了代码对该实现方式的依赖。可以采用面向接口编程的方式，使用 `Map` 接口声明变量，在创建对象时再指定具体实现类。

#### （3）输入读取及资源管理不够完善

`Parser` 类在创建标准输入读取器时没有显式指定字符集，输入内容的解码方式依赖运行环境的默认设置，在不同环境下可能产生差异。

此外，`getCommand()` 方法每次解析玩家输入时都会创建一个新的 `Scanner` 对象进行分词，使用结束后没有显式关闭。可以根据不同读取器的用途分别管理其生命周期，在完成当前行的分词后及时关闭局部读取器，同时保留游戏运行期间需要持续使用的标准输入读取器。

#### （4）循环中的字符串拼接存在优化空间

`Room` 类的 `getExitString()` 方法通过遍历出口映射的键集合，使用 `+=` 运算符将各个出口方向依次拼接到字符串中。

由于 Java 中的 `String` 对象具有不可变性，循环拼接字符串可能产生额外的中间对象。在当前样例工程中，每个房间的出口数量较少，该问题对实际运行效率的影响有限。随着地图规模及房间出口数量的增加，可以考虑使用 `StringBuilder` 完成字符串拼接。

#### （5）游戏逻辑与控制台输出存在耦合

本次检查中共有 19 条警告与标准输出流的使用有关，占全部警告的 55.88%。这些输出语句主要分布在 `Game`、`CommandWords` 和 `Parser` 类中，用于显示游戏欢迎信息、命令提示、房间描述及操作结果。

考虑到样例工程采用命令行交互方式，直接使用 `System.out` 输出信息符合当前的功能需求。但部分游戏逻辑与控制台输出直接关联，在进行单元测试或扩展其他交互方式时，需要额外处理输入输出问题。因此，后续设计中可以适当降低游戏逻辑对具体交互方式的依赖。

### 3. 功能设计缺陷分析

结合样例工程的源代码及后续功能扩充的需求，从面向对象设计的角度分析现有工程存在的设计缺陷。

#### （1）命令分派依赖条件分支

`Game` 类的 `processCommand()` 方法通过连续的 `if-else` 语句判断命令词，并调用相应的方法执行操作。

```java
if (commandWord.equals("help")) {
    printHelp();
} else if (commandWord.equals("go")) {
    goRoom(command);
} else if (commandWord.equals("quit")) {
    wantToQuit = quit(command);
}
```

每增加一种命令，都需要修改该方法并增加相应的条件分支。随着命令数量的增加，方法的复杂度也会不断提高，不符合开闭原则（Open-Closed Principle）。

#### （2）命令词与执行逻辑分散维护

`CommandWords` 类通过静态数组 `VALID_COMMANDS` 保存合法命令词，而命令的分派及执行逻辑由 `Game` 类维护。

以新增查看房间信息的 `look` 命令为例，需要同时修改命令词数组、命令分派逻辑并编写对应的执行方法。若遗漏其中某处修改，可能导致命令能够被识别却无法执行，或者已经实现的命令无法被识别。

#### （3）Game 类承担的职责过多

`Game` 类同时负责地图初始化、游戏状态维护、主循环控制、命令分派及具体命令的执行。

随着游戏功能的扩充，各类命令的执行逻辑将进一步增加该类的规模，不符合单一职责原则（Single Responsibility Principle），也增加了独立测试各个命令的难度。

#### （4）依赖对象的创建与使用存在耦合

`Parser` 类在构造方法中直接创建 `CommandWords` 对象及基于 `System.in` 的 `Scanner` 对象。

这种方式限制了外部对依赖对象的选择。例如，在对命令解析功能进行单元测试时，难以直接传入预先设置好的测试输入，也不便于多个对象共享同一个命令注册表。

### 4. 改进方案设计

#### （1）引入命令模式

采用[命令模式（Command Pattern）](https://refactoring.guru/zh/design-patterns/command)，保留原有 `Command` 类用于存储命令词及参数，新增 `CommandHandler` 接口，统一定义 `execute()` 方法，并将不同命令的执行逻辑封装到独立的处理类中。

| 命令词 | 命令处理类 | 主要职责 |
|---|---|---|
| `go` | `GoHandler` | 检查移动方向并处理房间移动 |
| `quit` | `QuitHandler` | 检查命令参数并判断是否退出游戏 |
| `help` | `HelpHandler` | 显示帮助信息及可用命令列表 |

各命令处理类通过实现 `execute()` 方法完成对应操作，并返回布尔值，表示是否结束游戏。

#### （2）建立统一的命令注册表

将 `CommandWords` 类中的静态数组替换为 `Map<String, CommandHandler>` 映射表，使用 `LinkedHashMap` 作为具体实现，以保留原有的命令展示顺序。

| 功能 | 实现方式 |
|---|---|
| 命令注册 | 建立命令词与处理对象之间的映射关系 |
| 命令识别 | 通过 `containsKey()` 判断命令是否合法 |
| 命令分派 | 通过 `get()` 获取处理对象并调用 `execute()` 方法 |
| 命令展示 | 通过 `keySet()` 获取全部已注册的命令词 |

采用该方案后，新增命令只需编写对应的处理类并完成注册，无需修改 `processCommand()` 方法中的分派逻辑。

#### （3）采用构造方法注入依赖

通过构造方法向 `Parser` 类传入 `CommandWords` 和 `Scanner` 对象，使 `Game` 与 `Parser` 共同使用同一个命令注册表。

在进行单元测试时，可以传入包含指定测试数据的 `Scanner` 对象，降低命令解析功能对控制台输入的依赖。

#### （4）改进资源管理及其他代码质量问题

结合前述 PMD 静态代码分析结果，计划对以下问题进行改进。

| 改进内容 | 改进方式 |
|---|---|
| 成员变量声明 | 对初始化后无需重新赋值的成员变量添加 `final` 修饰符 |
| 集合类型声明 | 使用 `Map` 接口声明房间出口映射 |
| 输入字符集 | 创建输入读取器时显式指定字符集 |
| 资源管理 | 使用 `try-with-resources` 自动关闭用于单行分词的 `Scanner` 对象 |
| 字符串拼接 | 使用 `StringBuilder` 构建房间出口信息 |
| 控制台输出 | 降低游戏逻辑对 `System.out` 的直接依赖，方便后续单元测试 |

### 5. 项目构建与依赖管理

为统一项目构建方式，方便后续功能扩充及单元测试，引入 [Apache Maven](https://maven.apache.org/) 进行项目构建及依赖管理，并通过 Maven Wrapper 统一 Maven 版本。

在项目根目录下创建 `pom.xml` 文件，保留样例工程原有的源码目录结构，主要配置如下。

| 配置项 | 配置内容 | 作用 |
|---|---|---|
| Maven 版本 | 3.9.16 | 统一项目构建环境 |
| Java 编译目标 | Java 17 | 指定源代码编译目标版本 |
| 测试框架 | JUnit Jupiter 5.14.5 | 为后续单元测试提供支持 |
| 源码目录 | `src` | 存放项目源代码 |
| 测试目录 | `test` | 存放单元测试代码 |
| 构建输出目录 | `target` | 存放编译及打包生成的文件 |

同时，在 `.gitignore` 文件中添加 `/target/`，避免将 Maven 构建过程中生成的文件提交至版本库。

### 6. 重构方案的实现

#### （1）命令模式的实现

新增 `CommandHandler` 接口，统一定义命令处理类的执行方法。

```java
interface CommandHandler {

    boolean execute(Command command, Game game);
}
```

将原有 `Game` 类中的命令执行逻辑分别封装至 `GoHandler`、`QuitHandler` 和 `HelpHandler` 三个命令处理类中。

以 `GoHandler` 类为例。

```java
final class GoHandler implements CommandHandler {

    GoHandler() {
    }

    @Override
    public boolean execute(final Command command, final Game game) {
        if (!command.hasSecondWord()) {
            game.printLine("Go where?");
            return false;
        }

        String direction = command.getSecondWord();
        Room nextRoom = game.tryMove(direction);
        if (nextRoom == null) {
            game.printLine("There is no door!");
        } else {
            game.printLine(nextRoom.getLongDescription());
        }

        return false;
    }
}
```

`GoHandler` 类负责检查命令参数、处理房间移动并反馈执行结果。各命令处理类通过实现 `execute()` 方法完成对应操作，返回值表示是否结束游戏。

改进后的优点如下。

- 将不同命令的执行逻辑独立封装，符合单一职责原则。
- 降低 `Game` 类的代码复杂度。
- 便于独立维护及测试各个命令。

#### （2）统一命令注册表的实现

移除 `CommandWords` 类中原有的静态命令词数组，建立命令词与命令处理对象之间的映射关系。

```java
private final Map<String, CommandHandler> handlers;

public CommandWords() {
    handlers = new LinkedHashMap<>();
    register("go", new GoHandler());
    register("quit", new QuitHandler());
    register("help", new HelpHandler());
}

private void register(final String word, final CommandHandler handler) {
    handlers.put(word, handler);
}
```

通过注册表完成命令识别及处理对象的查找。

```java
public boolean isCommand(final String word) {
    return handlers.containsKey(word);
}

CommandHandler getHandler(final String word) {
    return handlers.get(word);
}
```

通过遍历注册表的键集合生成可用命令列表。

```java
public String getCommandList() {
    StringBuilder result = new StringBuilder();

    for (String word : handlers.keySet()) {
        result.append(word).append("  ");
    }

    return result.toString();
}
```

使用 `Map` 接口声明命令注册表，采用 `LinkedHashMap` 作为具体实现，使帮助信息中的命令展示顺序与注册顺序保持一致。

改进后的优点如下。

- 统一管理命令的注册、识别、查找及展示。
- 避免命令词与执行逻辑分散维护造成的不一致。
- 在哈希分布良好的情况下，命令查找的平均时间复杂度由 O(n) 降低至 O(1)。

#### （3）重构命令分派逻辑

移除 `Game` 类的 `processCommand()` 方法中原有的连续条件分支，通过命令注册表完成命令分派。

```java
private boolean processCommand(final Command command) {
    CommandHandler handler =
            commands.getHandler(command.getCommandWord());

    if (handler == null) {
        output.println("I don't know what you mean...");
        return false;
    }

    return handler.execute(command, this);
}
```

当玩家输入命令后，程序根据命令词查找对应的处理对象。若查找失败，则提示玩家输入了未知命令，否则调用相应处理对象的 `execute()` 方法。

以新增查看房间信息的 `look` 命令为例，若后续需要扩充该功能，在编写 `LookHandler` 类后，只需在 `CommandWords` 类的构造方法中增加一条注册语句。

```java
register("look", new LookHandler());
```

即可完成新命令的注册，并同步更新命令识别及帮助列表。

改进后的优点如下。

- 新增命令无需修改 `processCommand()` 方法，符合开闭原则。
- 避免条件分支随命令数量增加而不断膨胀。
- 降低命令分派逻辑与具体命令实现之间的耦合程度。

#### （4）实现构造方法依赖注入

由 `Main` 类统一创建命令注册表及输入读取器，并将相关依赖传入 `Game` 类。

```java
CommandWords commands = new CommandWords();

Scanner reader = new Scanner(
        System.in, StandardCharsets.UTF_8);

Game game = new Game(commands, reader, System.out);
game.play();
```

修改 `Game` 类的构造方法。

```java
public Game(final CommandWords registry,
            final Scanner input,
            final PrintStream out) {
    commands = registry;
    parser = new Parser(commands, input);
    output = out;

    createRooms();
}
```

修改 `Parser` 类的构造方法。

```java
public Parser(final CommandWords registry,
              final Scanner input) {
    commands = registry;
    reader = input;
}
```

通过构造方法传入对象所需的依赖，使 `Game` 与 `Parser` 共同使用同一个命令注册表，保证命令识别与命令分派的一致性。

改进后的优点如下。

- 将依赖对象的创建与使用分离。
- 明确各个类之间的依赖关系。
- 支持在单元测试中传入预先构造的测试对象。

#### （5）实现输入输出解耦

将原有分散在各个类中的控制台输出操作交由 `Game` 类统一管理，通过构造方法传入的 `PrintStream` 对象完成信息输出。

```java
void printLine(final String message) {
    output.println(message);
}

void showCommands() {
    output.println(commands.getCommandList());
}
```

各命令处理类通过调用上述方法反馈执行结果。以 `QuitHandler` 类为例。

```java
@Override
public boolean execute(final Command command, final Game game) {
    if (command.hasSecondWord()) {
        game.printLine("Quit what?");
        return false;
    }
    return true;
}
```

同时，将命令输入提示移至 `Game` 类的游戏主循环中，`Parser` 类仅负责读取及解析命令。

重构后，仅 `Main` 类直接引用 `System.in` 和 `System.out`。

改进后的优点如下。

- 降低游戏逻辑对控制台输入输出的依赖。
- 可以使用预设字符串模拟玩家输入。
- 可以通过内存输出流收集程序输出，方便自动化测试。

#### （6）其他代码质量改进

结合前述 PMD 静态代码分析结果，在重构过程中对以下问题进行了修正。

##### ① 成员变量及集合类型声明

```java
private final String description;
private final Map<String, Room> exits;
```

使用 `final` 限制成员变量的重新赋值，并通过 `Map` 接口声明出口映射，降低对具体集合实现类的依赖。

##### ② 输入资源管理

```java
try (Scanner tokenizer = new Scanner(inputLine)) {
    if (tokenizer.hasNext()) {
        word1 = tokenizer.next();

        if (tokenizer.hasNext()) {
            word2 = tokenizer.next();
        }
    }
}
```

使用 `try-with-resources` 自动关闭用于单行分词的 `Scanner` 对象，避免手动管理临时读取器的生命周期。

##### ③ 字符串拼接

```java
StringBuilder result = new StringBuilder("Exits:");
for (String exit : exits.keySet()) {
    result.append(' ').append(exit);
}
return result.toString();
```

使用 `StringBuilder` 替换循环中的字符串累加操作，减少字符串拼接过程中可能产生的中间对象。

此外，同步更新包、类、成员变量及方法的 Javadoc 注释，使其与重构后的代码结构及功能保持一致。

#### （7）单元测试

针对重构后的命令处理机制及房间移动功能，使用 JUnit 5 在 `test/cn/edu/whut/sept/zuul` 目录下编写了 4 个测试类，共 15 个测试用例。

| 测试类 | 被测类 | 测试用例 | 数量（个） |
|---|---|---|---:|
| `CommandWordsTest` | `CommandWords` | 查询已注册命令对应的处理器、查询未知命令、检查命令列表的展示顺序 | 3 |
| `ParserTest` | `Parser` | 解析带参数的命令、无参数的命令、未知命令及空白输入 | 4 |
| `CommandHandlerTest` | `GoHandler` | 指定有效方向、缺少方向参数、指定无效方向 | 3 |
| `CommandHandlerTest` | `HelpHandler` | 显示帮助信息及已注册的命令列表 | 1 |
| `CommandHandlerTest` | `QuitHandler` | 无参数时退出游戏、携带多余参数时拒绝退出 | 2 |
| `GameTest` | `Game` | 移动成功后更新玩家位置、移动失败后保留原位置 | 2 |
| **合计** | | | **15** |

测试 `GoHandler` 时，预先设定移动结果，通过内存输出流检查处理器的提示信息。测试 `Game` 的 `tryMove()` 方法时，使用样例工程中的实际地图。例如，玩家进入实验室后向南移动失败，再向东移动仍能进入办公室，说明移动失败后玩家仍在实验室。

通过 Maven Wrapper 运行上述测试，15 个用例全部通过，失败、错误及跳过的用例数均为 0。测试结果如下图所示。

![JUnit 5 单元测试结果](img/test/unit-test-results.png)

## 项目版本管理与开发流程

### 1. 分支管理策略

本项目使用 Git 进行版本管理，通过 GitHub 远程仓库保存开发成果及版本变更记录。

在样例工程分析阶段，主要在 `master` 分支完成工程运行验证、代码结构分析及 UML 类图绘制。考虑到后续涉及代码标注、结构优化及功能扩充等工作，从代码标注阶段开始采用分支开发的方式进行版本维护。

各分支的命名及用途约定如下。

| 分支名称 | 主要用途 |
| --- | --- |
| `master` | 主分支，保存经过验证的阶段性开发成果 |
| `docs/javadoc` | 完成样例工程的 Javadoc 代码标注 |
| `refactor/*` | 对现有代码结构及设计进行优化 |
| `feature/*` | 开发独立的扩展功能 |
| `fix/*` | 修复程序运行过程中发现的问题 |
| `test/*` | 编写及完善单元测试用例 |

### 2. 提交信息规范

后续开发参考 Conventional Commits（约定式提交）规范编写提交信息，采用以下格式。

```text
<类型>(<作用范围>): <简要描述>

<详细说明>
```

其中，作用范围及详细说明根据实际修改内容选择性填写。

| 提交类型 | 含义 |
| --- | --- |
| `docs` | 修改项目文档及代码注释 |
| `feat` | 增加新功能 |
| `fix` | 修复程序缺陷 |
| `refactor` | 重构现有代码 |
| `style` | 调整代码格式，不改变程序逻辑 |
| `test` | 增加或修改测试用例 |
| `revert` | 撤销已有提交产生的修改 |

每次提交围绕一个相对独立的修改内容展开，提交标题概括本次修改，必要时在正文中补充修改原因及实现思路。

### 3. 分支开发与合并流程

后续各项开发工作按照以下流程进行。

1. 同步本地与远程主分支，确保开发版本一致。
2. 根据开发任务创建相应的独立分支。
3. 在分支中分阶段完成开发工作，检查文件差异并及时提交。
4. 将本地分支推送至远程仓库，保存开发过程记录。
5. 对修改内容进行检查及必要的编译、运行与测试。
6. 确认修改符合预期后，将开发分支合并至主分支，并同步远程仓库。

合并独立开发分支时，采用 `git merge --no-ff` 保留分支合并记录，便于后续查看各项开发任务对应的提交历史。

### 4. 版本标签管理

使用 Git Tag 标记项目的重要阶段性版本，便于后续进行版本定位、差异比较及历史版本回溯。

### 5. 参考资料

- [Conventional Commits — 约定式提交 1.0.0](https://www.conventionalcommits.org/zh-hans/v1.0.0/)

## 游戏功能扩充与实现

### 1. 扩充需求及总体设计

#### 1.1 扩充需求

原版 World of Zuul 是一款基于命令行的文字冒险游戏，玩家可以通过 `go` 命令在校园的五个房间之间移动，使用 `help` 命令查看帮助信息，并通过 `quit` 命令退出游戏。原版游戏的功能较为简单，缺少物品交互、玩家状态管理以及明确的游戏目标。

在完成样例工程的代码分析及重构后，根据 `README.md` 中提出的功能扩充要求，选取第 1～5 项及第 8 项进行实现，具体内容如下表所示。

| 序号 | 功能扩充要求 | 具体实现内容 |
| :---: | --- | --- |
| 1 | 实现 `look` 命令 | 为房间增加物品管理功能，支持存放任意数量的物品，并查看物品的名称、描述及重量等信息。 |
| 2 | 实现 `back` 命令 | 记录玩家上一次所在的房间，允许玩家返回上一房间。 |
| 3 | 实现高级 `back` 命令 | 保存玩家的移动历史，支持连续回退，直至返回游戏起点。 |
| 4 | 增加具有传输功能的房间 | 玩家进入传送房间后，随机传送至校园中的其他房间。 |
| 5 | 新建独立的 `Player` 类 | 实现玩家属性管理、背包管理、物品拾取及丢弃、负重限制、物品清单查看和魔法饼干等功能。 |
| 8 | 增加数据库功能 | 使用 SQLite 数据库实现游戏状态及用户设置的持久化存储。 |

在上述功能的基础上，进一步增加以下扩展功能，以丰富游戏内容及完善游戏体验。

- **校园探索**　增加校园地图、储物柜、钥匙及物品线索等交互内容，丰富各个房间的场景描述及物品配置。
- **批量物品管理**　支持同名物品的分组显示、批量拾取及批量丢弃。
- **游戏胜利条件**　设置明确的任务目标，增加 `submit` 命令，实现任务提交及胜利判定。
- **本地账号管理**　支持账号注册、登录及退出，实现不同玩家之间的游戏存档及用户设置隔离。
- **存档管理**　支持多存档、存档列表查询、自动存档及继续游戏等功能。

#### 1.2 总体设计

扩充后的游戏以校园探索为背景，玩家从学校正门出发，需要在校园中寻找教材（book）和实验报告（report），将两件物品带到计算机管理办公室，并通过 `submit` 命令提交任务，取得游戏胜利。

为了使各项扩充功能之间产生联系，将玩家的初始负重上限设置为 700 克，教材和实验报告的重量分别为 650 克和 80 克，两件物品的总重量超过了玩家的初始负重上限。因此，玩家需要在校园中寻找随机放置的魔法饼干，食用后将负重上限提升至 1000 克，才能同时携带两件任务物品。

玩家还可以通过拾取地图了解校园布局，利用钥匙打开酒吧中的储物柜获取魔法饼干的位置线索，或通过随机传送房间探索校园。游戏过程中，玩家可以随时保存游戏进度，并在下次启动游戏时继续游玩。

在程序设计方面，沿用前文重构后的命令模式，根据各个类所承担的职责，将游戏功能划分为以下五个部分。

| 功能模块 | 主要涉及的类 | 主要职责 |
| --- | --- | --- |
| 游戏控制模块 | `Main`、`Game` | 负责游戏初始化、主循环控制、命令分派及游戏状态管理。 |
| 命令处理模块 | `Parser`、`Command`、`CommandWords`、`CommandHandler` 及其实现类 | 负责用户输入解析、命令注册、参数校验及具体命令的执行。 |
| 校园环境模块 | `Campus`、`CampusStock`、`Room`、`TeleportRoom`、`Item`、`ItemList` | 负责校园地图构建、房间管理、物品配置、物品展示及随机传送。 |
| 玩家及任务模块 | `Player`、`WinCondition` | 负责玩家属性、移动历史、背包物品、负重管理及游戏胜利条件判定。 |
| 数据持久化模块 | `GameDatabase`、`GameSnapshot`、`SnapshotStore`、`UserSettings`、`SettingsStore`、`AccountStore` | 负责数据库初始化、游戏快照管理、存档读写、用户设置及本地账号管理。 |

通过上述职责划分，使各个功能模块能够相对独立地进行开发和测试。新增游戏命令时，只需编写相应的命令处理类并在统一命令注册表中完成注册，从而减少对原有命令分派逻辑的修改，提高程序的可维护性和可扩展性。

### 2. 扩充后的工程结构及 UML 类图

#### 2.1 扩充后的工程结构

原版工程仅包含 6 个 Java 类。随着游戏功能的不断扩充，新增了玩家管理、物品管理、命令处理、数据库存储及用户设置等相关类。

扩充后的工程保留原有的 `cn.edu.whut.sept.zuul` 包结构，引入 Maven 进行项目构建及依赖管理，并将游戏源代码与单元测试代码分别存放在 `src` 和 `test` 目录下。目前，`src` 目录下共有 42 个 Java 文件，`test` 目录下共有 19 个 Java 文件。

扩充后的主要工程目录结构如下。

```text
world-of-zuul-1-template/
├── .github/
│   └── workflows/
│       ├── linter.yml              # 代码规范检查工作流
│       └── maven.yml               # 自动构建及测试工作流
├── .mvn/
│   └── wrapper/                    # Maven Wrapper 配置
├── src/
│   └── cn/edu/whut/sept/zuul/
│       ├── Main.java               # 程序入口
│       ├── Game.java               # 游戏流程控制
│       ├── Parser.java             # 用户输入解析
│       ├── Command.java            # 命令及参数封装
│       ├── CommandWords.java       # 命令注册及管理
│       ├── CommandHandler.java     # 命令处理器接口
│       ├── GoHandler.java          # 移动命令处理
│       ├── LookHandler.java        # 查看房间命令处理
│       ├── BackHandler.java        # 回退命令处理
│       ├── TakeHandler.java        # 拾取物品命令处理
│       ├── DropHandler.java        # 丢弃物品命令处理
│       ├── ...                     # 其他命令处理类
│       ├── SlotHandler.java        # 存读档命令抽象类
│       ├── Campus.java             # 校园地图及游戏环境初始化
│       ├── CampusStock.java        # 校园物品配置
│       ├── Room.java               # 房间及出口管理
│       ├── TeleportRoom.java       # 随机传送房间
│       ├── Item.java               # 物品属性定义
│       ├── ItemList.java           # 物品分组及信息展示
│       ├── Player.java             # 玩家状态及背包管理
│       ├── WinCondition.java       # 游戏胜利条件判定
│       ├── GameDatabase.java       # 数据库连接及初始化
│       ├── GameSnapshot.java       # 游戏快照管理
│       ├── SnapshotStore.java      # 游戏存档的保存与读取
│       ├── UserSettings.java       # 用户设置封装
│       ├── SettingsStore.java      # 用户设置的保存与读取
│       ├── AccountStore.java       # 本地账号管理
│       └── package-info.java       # 包级说明
├── test/
│   ├── cn/edu/whut/sept/zuul/
│   │   ├── GameTest.java           # 游戏流程测试
│   │   ├── PlayerTest.java         # 玩家功能测试
│   │   ├── CommandHandlerTest.java # 命令处理功能测试
│   │   ├── ...                     # 其他单元测试类
│   │   ├── DatabaseTestSupport.java # 数据库测试辅助类
│   │   └── package-info.java       # 测试包说明
│   └── SYSTEM_TEST.md              # 系统测试用例
├── img/                            # 报告相关图片
├── .gitignore                      # Git 忽略规则
├── mvnw                            # Maven Wrapper 启动脚本
├── mvnw.cmd                        # Windows 启动脚本
├── pom.xml                         # Maven 项目配置
├── README.md                       # 实训任务及游戏说明
└── REPORT.md                       # 实训报告
```

其中，命令处理部分共包含 20 个具体的命令处理类，负责处理游戏中的 22 个命令。`register`、`login` 和 `logout` 三个账号管理命令共用 `AccountHandler` 类，`save` 和 `load` 命令则通过继承 `SlotHandler` 抽象类复用存档名称的校验逻辑。

#### 2.2 扩充后的 UML 类图

考虑到功能扩充后的工程涉及较多的类，为便于展示各个类之间的关系，将 UML 类图划分为游戏核心对象、命令处理及数据持久化三个部分。各类图主要展示相关类的核心属性和方法，省略部分构造方法、辅助方法及简单的属性访问方法。

##### （1）游戏核心对象类图

![图1 游戏中的主要对象及其关系](img/uml/game-core.png)

**类间关系说明**

- `Game` 与 `Campus`、`Player` 之间为关联关系。`Game` 在初始化游戏时创建校园及玩家对象，负责协调游戏过程中各个对象之间的交互。
- `Campus` 统一管理校园中的房间及物品，负责设置房间之间的出口关系、初始化物品分布及创建游戏胜利条件。
- `Player` 与 `Room` 之间为关联关系。玩家通过 `currentRoom` 属性记录当前所在的房间，通过 `roomHistory` 保存移动历史。
- `Room` 和 `Player` 均可持有多个 `Item` 对象，分别表示房间内的物品和玩家背包中的物品。
- `TeleportRoom` 继承 `Room` 类，通过重写 `enter()` 方法实现随机传送功能。
- `WinCondition` 保存任务提交地点及指定任务物品的引用，根据玩家当前位置及背包中的物品判断是否满足游戏胜利条件。

##### （2）命令处理类图

![图2 命令注册表及命令处理器](img/uml/command-handling.png)

**类间关系说明**

- `Game` 和 `Parser` 共用同一个 `CommandWords` 对象，保证命令解析与命令执行使用相同的命令注册信息。
- `CommandWords` 使用 `Map<String, CommandHandler>` 保存命令词与命令处理器之间的映射关系。
- `CommandHandler` 接口定义统一的 `execute()` 方法，各个具体命令处理类通过实现该接口完成相应的功能。
- `Game` 通过 `processCommand()` 方法取得对应的命令处理器，并调用其 `execute()` 方法执行命令。

以玩家输入 `go east` 为例，`Parser` 首先将输入解析为 `Command` 对象，随后 `Game` 根据命令词 `go` 从 `CommandWords` 中取得 `GoHandler` 对象，调用其 `execute()` 方法完成玩家移动及房间信息的显示。

##### （3）数据持久化类图

![图3 游戏存档、账号和用户设置的读写关系](img/uml/data-persistence.png)

**类间关系说明**

- `GameDatabase` 负责 SQLite 数据库连接、数据表初始化及数据库结构版本管理，为各个数据存储类提供数据库连接。
- `SnapshotStore` 依赖 `GameSnapshot` 类，通过游戏快照完成玩家位置、移动历史、背包物品、房间物品分布及储物柜状态等数据的保存与恢复。
- `SettingsStore` 依赖 `UserSettings` 类，负责保存和读取玩家默认姓名及自动查看房间物品的开关状态。
- `AccountStore` 负责本地账号的注册及身份验证，并根据账号对应的唯一标识获取独立的数据库文件。

通过将游戏存档、用户设置及账号管理分别交由不同的类处理，可以保证各部分数据相互独立。例如，玩家读取历史存档时，可以恢复存档中的玩家姓名，同时保留当前用户设置中的默认姓名及自动查看物品的开关状态。

### 3. 实现 `look` 命令

#### 3.1 需求分析

根据 `README.md` 中的第一个功能扩充要求，扩展游戏中的房间，使一个房间能够存放任意数量的物品，每个物品具有相应的描述和重量，玩家进入房间后可以通过 `look` 命令查看当前房间的信息以及房间内的所有物品信息。

结合游戏的实际需求，将该功能进一步细化为以下几点。

- 每个物品具有名称、描述和重量等基本属性。
- 每个房间可以独立存放多个物品，允许存在多个同名物品。
- 玩家输入 `look` 命令后，显示当前房间的位置、出口方向、场景描述以及物品信息。
- 对于名称、描述及重量相同的物品，合并显示其数量、单件重量及总重量。
- 当房间内没有物品时，系统给出相应提示。
- 部分物品具有特殊用途，玩家可以通过查看物品描述获得进一步探索校园的线索。

#### 3.2 功能设计

**（1）物品类设计**

在原有工程中新建 `Item` 类，用于描述游戏中的物品。该类的主要属性如下表所示。

| 属性名称 | 数据类型 | 属性说明 |
| --- | --- | --- |
| `name` | `String` | 物品名称，用于命令中的物品识别 |
| `description` | `String` | 物品的详细描述 |
| `weightInGrams` | `int` | 物品重量，以克为单位 |
| `magicCookie` | `boolean` | 标识该物品是否为魔法饼干 |

物品的各项属性在创建时确定，使用 `final` 关键字进行修饰，避免物品在游戏过程中被随意修改。

**（2）房间物品的数据结构设计**

原版 `Room` 类主要使用 `HashMap` 保存房间的出口信息。为了实现房间物品管理功能，在 `Room` 类中增加 `List<Item>` 类型的成员变量，并使用 `ArrayList` 进行初始化。

选择 `ArrayList` 的原因如下。

- 可以根据房间内物品数量动态扩充容量。
- 允许存放多个同名物品。
- 保留物品的添加顺序，便于物品的查找、展示及批量操作。
- 便于后续实现物品在房间与玩家背包之间的转移。

对于同名物品，游戏为每件物品分别创建独立的 `Item` 对象，在显示时进行分组统计。例如，讲堂中存放的三支粉笔分别对应三个物品对象，玩家可以单独拾取其中一支，也可以一次拾取多支。

**（3）房间物品配置方案**

根据校园中各个房间的实际用途，为不同房间配置相应的物品。

| 房间 | 物品名称 | 物品描述 | 单件重量（g） | 数量 |
| --- | --- | --- | ---: | ---: |
| 学校正门 | map | 校园地图 | 20 | 1 |
| 学校正门 | key | 黄铜钥匙 | 35 | 1 |
| 学校正门 | umbrella | 雨伞 | 180 | 1 |
| 讲堂 | book | 教材 | 650 | 1 |
| 讲堂 | chalk | 粉笔 | 5 | 3 |
| 讲堂 | microphone | 无线麦克风 | 160 | 1 |
| 校园酒吧 | dice | 骰子 | 8 | 2 |
| 校园酒吧 | bottle | 玻璃瓶 | 200 | 2 |
| 计算机实验室 | report | 实验报告 | 80 | 1 |
| 计算机实验室 | usb | U 盘 | 10 | 2 |
| 计算机实验室 | keyboard | 键盘 | 720 | 1 |
| 计算机管理办公室 | pen | 钢笔 | 10 | 3 |
| 计算机管理办公室 | notebook | 笔记本 | 110 | 1 |
| 计算机管理办公室 | folder | 文件夹 | 40 | 1 |
| 随机房间 | cookie | 魔法饼干 | 50 | 1 |

游戏共配置 15 种物品，合计 22 件。其中，魔法饼干在每次游戏初始化时随机放置，其余物品具有固定的初始位置。

#### 3.3 功能实现

**（1）创建 Item 类**

新建 `Item.java` 文件，通过构造方法完成物品属性的初始化，并提供相应的访问方法。

```java
public final class Item {

    static final String COOKIE_NAME = "cookie";

    private static final int COOKIE_WEIGHT = 50;

    private final String name;

    private final String description;

    private final int weightInGrams;

    private final boolean magicCookie;

    public Item(final String itemName, final String itemDescription,
                final int grams) {
        this(itemName, itemDescription, grams, false);
    }

    private Item(final String itemName, final String itemDescription,
                 final int grams, final boolean isCookie) {
        name = Objects.requireNonNull(itemName, "itemName").strip();
        description = Objects.requireNonNull(
                itemDescription, "itemDescription").strip();
        if (name.isEmpty() || description.isEmpty()) {
            throw new IllegalArgumentException(
                    "An item needs a name and a description.");
        }
        if (grams < 0) {
            throw new IllegalArgumentException("Weight cannot be negative.");
        }
        weightInGrams = grams;
        magicCookie = isCookie;
    }

    static Item createMagicCookie() {
        return new Item(COOKIE_NAME,
                "A magic cookie. Take it and eat it to carry more.",
                COOKIE_WEIGHT, true);
    }

    boolean isMagicCookie() {
        return magicCookie;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getWeightInGrams() {
        return weightInGrams;
    }
}
```

在构造方法中，使用 `Objects.requireNonNull()` 检查传入的物品名称和描述是否为空引用，并通过 `strip()` 方法去除字符串首尾的空白字符。当物品名称或描述为空，或者物品重量为负数时，抛出相应异常。

此外，提供静态方法 `createMagicCookie()` 创建魔法饼干，通过 `magicCookie` 属性区分普通物品与魔法饼干，为后续实现 `eat cookie` 命令提供判断依据。

**（2）扩展 Room 类**

在 `Room` 类中增加物品列表 `items` 以及房间场景描述 `scene`，并对构造方法进行修改。

```java
private final String description;
private final String scene;
private final Map<String, Room> exits;
private final List<Item> items;

public Room(final String roomDescription) {
    this(roomDescription, "");
}

Room(final String roomDescription, final String detail) {
    scene = detail;
    this.description = roomDescription;
    exits = new HashMap<>();
    items = new ArrayList<>();
}
```

保留原有的单参数构造方法，同时增加包含场景描述的构造方法，使原有的房间创建方式能够继续使用。

在此基础上，增加物品添加、查询、移除及重量统计等方法。

```java
public void addItem(final Item item) {
    items.add(Objects.requireNonNull(item, "item"));
}

public List<Item> getItems() {
    return List.copyOf(items);
}

public long getTotalItemWeightInGrams() {
    return items.stream().mapToLong(Item::getWeightInGrams).sum();
}

Item findItem(final String itemName) {
    for (Item item : items) {
        if (item.getName().equals(itemName)) {
            return item;
        }
    }
    return null;
}

boolean removeItem(final Item item) {
    return items.remove(item);
}
```

各个方法的具体作用如下。

| 方法名称 | 方法说明 |
| --- | --- |
| `addItem()` | 向当前房间添加指定物品 |
| `getItems()` | 获取当前房间中的物品列表副本 |
| `getTotalItemWeightInGrams()` | 计算当前房间内所有物品的总重量 |
| `findItem()` | 根据物品名称查找对应的物品 |
| `removeItem()` | 从当前房间中移除指定物品 |

其中，`getItems()` 方法使用 `List.copyOf()` 返回不可修改的列表副本，避免其他类直接修改房间内部的物品集合。计算物品总重量时使用 `long` 类型，防止多个物品的重量累加产生整数溢出。

同时，修改原有的 `getLongDescription()` 方法，使其能够显示房间的场景描述。

```java
public String getLongDescription() {
    return "You are " + description + ".\n" + getExitString()
            + (scene.isEmpty() ? "" : "\n" + scene);
}
```

**（3）初始化房间及物品**

随着校园地图及物品数量的增加，将原有 `Game` 类中创建房间的相关逻辑提取至 `Campus` 类，统一完成房间创建、出口设置以及物品初始化。

以学校正门、讲堂及校园酒吧的创建为例。

```java
outside = new Room("outside the main entrance of the university",
        "Rain taps the gate. A bell rings in the theater to the east.");

Room theater = new Room("in a lecture theater",
        "A half-finished proof fills the blackboard.");

Room pub = new Room("in the campus pub",
        "A dart points to a brass locker. Try 'open locker'.");
```

在原有房间位置描述的基础上增加场景文字。例如，学校正门的场景描述提示玩家东侧存在讲堂，校园酒吧中的场景描述则引导玩家尝试打开储物柜。

创建游戏中的主要物品，并将其添加至相应的房间。

```java
final Item map = new Item("map",
        "Frayed at the folds. Pick it up and type 'map'.", 20);
final Item key = new Item("key", "A brass key stamped 'Pub'.", 35);
final Item book = new Item("book",
        "Your student ID is scrawled inside the cover.", 650);
final Item report = new Item("report",
        "Your lab results, minus one approval stamp.", 80);
final Item cookie = Item.createMagicCookie();

Map<String, Item> stock = new HashMap<>(Map.of(
        "campus_map", map, "brass_key", key,
        "textbook", book, "lab_report", report,
        "magic_cookie", cookie));

outside.addItem(map);
outside.addItem(key);
theater.addItem(book);
lab.addItem(report);

CampusStock.populate(rooms, stock);
items = Map.copyOf(stock);
```

对于后续增加的普通校园物品，使用 `CampusStock` 枚举统一管理其初始配置。部分枚举常量如下。

```java
UMBRELLA("outside", "umbrella",
        "Rain beads on the red fabric.", 180, 1),
CHALK("theater", "chalk", "White chalk for the board.", 5, 3),
MIC("theater", "microphone", "A wireless microphone.", 160, 1),
DICE("pub", "dice", "A six-sided die.", 8, 2),
BOTTLE("pub", "bottle", "An empty glass bottle.", 200, 2),
```

每个枚举常量依次指定物品所在房间的标识、物品名称、物品描述、单件重量以及初始数量。通过 `populate()` 方法批量创建物品。

```java
static void populate(final Map<String, Room> rooms,
                     final Map<String, Item> items) {
    for (CampusStock stock : values()) {
        for (int i = 1; i <= stock.count; i++) {
            Item item = new Item(stock.name, stock.description,
                    stock.weight);
            items.put(stock.name + "_" + i, item);
            rooms.get(stock.room).addItem(item);
        }
    }
}
```

以粉笔为例，程序根据初始数量创建三个独立的 `Item` 对象，并分别赋予 `chalk_1`、`chalk_2` 和 `chalk_3` 三个唯一标识。玩家在游戏过程中仍然可以统一使用 `chalk` 作为物品名称进行操作，而数据库可以通过不同的标识准确记录每支粉笔的位置。

**（4）实现物品信息的分组显示**

当房间中存在多个相同的物品时，逐件输出会导致大量重复信息。因此，新建 `ItemList` 类，将物品信息的分组及输出逻辑提取至 `show()` 方法中。

```java
static void show(final Game game, final List<Item> items,
                 final boolean detail) {
    Map<List<Object>, List<Item>> groups = items.stream().collect(
            Collectors.groupingBy(item -> List.of(item.getName(),
                    item.getWeightInGrams(), item.getDescription()),
                    LinkedHashMap::new, Collectors.toList()));

    for (List<Item> group : groups.values()) {
        Item item = group.get(0);
        int count = group.size();
        long weight = item.getWeightInGrams();
        String amount = count == 1 ? " (" + weight + " g)"
                : " x" + count + " (" + weight + " g each, "
                + count * weight + " g total)";
        String note = detail ? ": " + item.getDescription() : "";
        game.printLine("- " + item.getName() + amount + note);
    }
}
```

该方法通过 `Collectors.groupingBy()` 对物品进行分组，将名称、重量及描述均相同的物品归为一组，并使用 `LinkedHashMap` 保留物品首次出现的顺序。

例如，讲堂中的三支粉笔经过分组处理后，显示结果如下。

```text
- chalk x3 (5 g each, 15 g total): White chalk for the board.
```

参数 `detail` 用于控制是否显示物品的详细描述。`look` 命令需要显示物品描述，而后续的 `items` 命令主要用于查看物品数量及重量，两者可以复用该方法。

**（5）创建 LookHandler 命令处理类**

根据前文设计的命令模式，新建 `LookHandler` 类并实现 `CommandHandler` 接口。

```java
final class LookHandler implements CommandHandler {

    LookHandler() {
    }

    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'look' without an argument.");
            return false;
        }

        Room room = game.getCurrentRoom();
        game.printLine(room.getLongDescription());
        showItems(room, game);
        return false;
    }

    static void showItems(final Room room, final Game game) {
        List<Item> items = room.getItems();
        if (items.isEmpty()) {
            game.printLine("There are no items here.");
            return;
        }
        game.printLine("Items:");
        ItemList.show(game, items, true);
    }
}
```

当玩家输入 `look` 命令时，首先检查命令是否携带多余参数。参数正确时，通过 `game.getCurrentRoom()` 获取玩家当前所在的房间，调用 `getLongDescription()` 输出房间信息，再调用 `showItems()` 输出房间内的物品列表。

将物品展示逻辑单独提取至 `showItems()` 方法，也方便后续实现自动查看房间物品的功能。

最后，在 `CommandWords` 类的构造方法中注册 `look` 命令。

```java
register("look", new LookHandler());
```

**（6）扩展地图查看及储物柜功能**

为了增加校园探索过程中的物品交互，为校园地图和黄铜钥匙赋予相应的实际用途，并增加 `map` 和 `open` 两个命令。

- **校园地图**

玩家在学校正门拾取地图后，可以通过 `map` 命令查看校园各房间之间的连接关系以及当前位置。

在 `MapHandler` 类中实现地图查看功能。

```java
@Override
public boolean execute(final Command command, final Game game) {
    if (command.hasSecondWord()) {
        game.printLine("Type 'map' without an argument.");
    } else if (!game.getPlayer().getItems().contains(
            game.getCampus().getItem("campus_map"))) {
        game.printLine("Carry the map first. Try 'take map'.");
    } else {
        game.printLine("Campus map  (north is up)");
        game.printLine("[pub]---[outside]---[theater]");
        game.printLine("            |");
        game.printLine("          [lab]---[office]--->[portal]");
        game.printLine("The portal sends you to a random location.");
        game.printLine("You are here: "
                + game.getCampus().getRoomId(game.getCurrentRoom()));
    }
    return false;
}
```

程序在显示地图前检查玩家背包中是否携带校园地图。当玩家移动或回退后，再次使用 `map` 命令时，程序会根据当前所在房间更新位置提示。

- **储物柜及魔法饼干线索**

在校园酒吧中设置一个储物柜，玩家需要携带学校正门处的黄铜钥匙，输入 `open locker` 命令将其打开。储物柜中存放着一个能够指示魔法饼干位置的指南针。

在 `OpenHandler` 类中，通过以下方法获取魔法饼干的当前位置。

```java
private String locateCookie(final Campus campus, final Player player) {
    Item cookie = campus.getItem("magic_cookie");
    if (player.getItems().contains(cookie)) {
        return "The cookie is in your backpack.";
    }
    for (String id : campus.getRoomIds()) {
        Room room = campus.getRoom(id);
        if (room.getItems().contains(cookie)) {
            return "The cookie is " + room.getShortDescription() + ".";
        }
    }
    return "The cookie has been eaten.";
}
```

该方法首先检查魔法饼干是否位于玩家背包中，随后遍历校园中的各个房间，查找魔法饼干所在的位置。如果背包及所有房间中均不存在魔法饼干，则说明饼干已经被食用。

通过这种方式，即使玩家将魔法饼干拾取后丢弃在其他房间，指南针仍然能够提供正确的位置线索。

最后，在 `CommandWords` 类中注册新增命令。

```java
register("map", new MapHandler());
register("open", new OpenHandler());
```

通过上述功能的实现，玩家可以利用 `look` 命令查看房间环境及物品信息，并根据物品描述获取校园探索的线索，为后续实现玩家背包管理及游戏任务功能奠定基础。

### 4. 实现 `back` 命令以及高级 `back` 命令

#### 4.1 需求分析

根据 `README.md` 中的第二个和第三个功能扩充要求，在游戏中增加 `back` 命令，使玩家能够返回上一个房间，并进一步实现连续回退功能，允许玩家通过重复输入 `back` 命令逐层回退，直至返回游戏起点。

具体功能需求如下。

- 玩家每次成功移动时，记录移动前所在的房间。
- 玩家输入 `back` 命令后，返回上一个房间，并显示该房间的相关信息。
- 玩家可以连续使用 `back` 命令，按照与移动顺序相反的顺序逐个返回之前经过的房间。
- 当玩家没有可供回退的移动记录时，系统给出相应提示。
- 当玩家输入错误的移动方向或无效命令时，原有移动历史保持不变。
- 回退操作仅改变玩家所在的位置，保留已经拾取的物品及其他游戏状态。

#### 4.2 功能设计

**（1）移动历史的数据结构设计**

对于普通的 `back` 命令，可以通过增加一个 `Room` 类型的成员变量 `previousRoom`，保存玩家上一次所在的房间。当玩家移动时，将当前房间赋值给 `previousRoom`，即可实现返回上一房间的功能。

但是，当玩家连续经过多个房间时，单个变量只能保存最后一次移动前的位置，无法满足高级 `back` 命令的连续回退需求。

考虑到玩家回退时需要优先返回最近一次经过的房间，这一特点符合栈（Stack）后进先出（Last In First Out，LIFO）的原则，因此采用栈结构保存玩家的移动历史。

在 `Player` 类中使用 `Deque<Room>` 接口声明移动历史，并使用 `ArrayDeque` 作为具体实现。

```java
private final Deque<Room> roomHistory = new ArrayDeque<>();
```

`ArrayDeque` 是 Java 集合框架中基于可变长度数组实现的双端队列，可以通过 `push()` 和 `pop()` 方法实现栈的基本操作。

本功能主要使用以下方法。

| 方法名称 | 方法说明 | 在游戏中的作用 |
| --- | --- | --- |
| `push()` | 将元素压入栈顶 | 保存玩家移动前所在的房间 |
| `pop()` | 移除并返回栈顶元素 | 获取玩家需要返回的房间 |
| `isEmpty()` | 判断栈是否为空 | 判断是否存在可供回退的记录 |
| `clear()` | 清空栈中的所有元素 | 读档时清除当前移动历史 |
| `addAll()` | 按顺序添加集合中的元素 | 恢复存档中的移动历史 |

由于移动历史属于玩家自身的状态，将其封装在 `Player` 类中，与玩家当前位置、背包物品及负重上限等属性统一管理。

**（2）移动及回退过程设计**

以玩家从学校正门出发，向南进入计算机实验室，再向东进入计算机管理办公室为例，其移动及连续回退过程如下表所示。

| 操作步骤 | 执行命令 | 当前房间 | 历史栈（栈顶至栈底） | 栈操作 |
| :---: | --- | --- | --- | --- |
| 1 | 游戏初始化 | outside | `[]` | 创建空栈 |
| 2 | `go south` | lab | `[outside]` | outside 入栈 |
| 3 | `go east` | office | `[lab, outside]` | lab 入栈 |
| 4 | `back` | lab | `[outside]` | lab 出栈 |
| 5 | `back` | outside | `[]` | outside 出栈 |
| 6 | `back` | outside | `[]` | 栈为空，提示无法回退 |

上述过程对应的栈结构变化如下。

```text
   初始状态       go south        go east          back            back

                               ┌─────────┐
                               │   lab   │ ← 栈顶
               ┌─────────┐     ├─────────┤     ┌─────────┐
               │ outside │     │ outside │     │ outside │
  └─────────┘  └─────────┘     └─────────┘     └─────────┘    └─────────┘

   outside         lab           office            lab          outside
```

需要注意的是，玩家可以通过正常移动再次经过游戏起点。因此，判断能否继续回退时，应以历史栈是否为空作为判断依据。

#### 4.3 功能实现

**（1）在 Player 类中增加移动历史记录**

在 `Player` 类中增加相关成员变量，分别保存玩家当前位置及移动历史。

```java
private Room currentRoom;

private final Deque<Room> roomHistory = new ArrayDeque<>();
```

其中，`currentRoom` 保存玩家当前所在的房间对象，`roomHistory` 按照后进先出的顺序保存玩家之前经过的房间对象。每个玩家对象均拥有独立的移动历史。

**（2）修改玩家移动方法**

在 `Player` 类的 `tryMove()` 方法中增加移动历史记录功能。

```java
public Room tryMove(final String direction) {
    Room entrance = currentRoom.getExit(direction);
    if (entrance == null) {
        return null;
    }

    Room destination = entrance.enter();
    roomHistory.push(currentRoom);
    currentRoom = destination;
    return currentRoom;
}
```

该方法的执行过程如下。

1. 通过 `currentRoom.getExit(direction)` 获取指定方向对应的出口。
2. 如果该方向不存在出口，则返回 `null`，玩家当前位置及移动历史保持不变。
3. 调用 `entrance.enter()` 方法获取玩家实际到达的房间。
4. 调用 `roomHistory.push(currentRoom)`，将移动前所在的房间压入历史栈。
5. 更新玩家当前位置，并返回移动后的房间对象。

在确定玩家能够成功移动后再进行入栈操作，可以避免玩家因输入错误方向而产生无效的移动记录。

此外，通过调用 `enter()` 方法获取实际目的地，也为后续随机传送房间功能的实现提供了支持。

**（3）实现连续回退方法**

在 `Player` 类中新增 `tryGoBack()` 方法，实现玩家位置的回退。

```java
public Room tryGoBack() {
    if (roomHistory.isEmpty()) {
        return null;
    }
    currentRoom = roomHistory.pop();
    return currentRoom;
}
```

首先通过 `isEmpty()` 方法判断历史栈是否为空。当栈为空时，返回 `null`。当栈中存在移动记录时，通过 `pop()` 方法取出栈顶的房间对象，并将其赋值给 `currentRoom`，完成本次回退操作。

回退过程中直接修改玩家当前位置，可以避免再次调用普通移动方法而产生新的入栈记录。

例如，玩家从学校正门移动至实验室后执行 `back`，如果回退时再次将实验室压入历史栈，下一次执行 `back` 时又会返回实验室，导致玩家在两个房间之间反复切换，无法实现连续回退。

通过上述设计，每次成功执行 `back` 命令都会减少一条移动历史记录，从而同时满足普通回退及高级回退的功能需求。

**（4）创建 BackHandler 命令处理类**

新建 `BackHandler.java` 文件，实现 `CommandHandler` 接口，负责处理玩家输入的 `back` 命令。

```java
final class BackHandler implements CommandHandler {

    BackHandler() {
    }

    @Override
    public boolean execute(final Command command, final Game game) {
        if (command.hasSecondWord()) {
            game.printLine("Type 'back' without an argument.");
            return false;
        }

        Room previousRoom = game.getPlayer().tryGoBack();
        if (previousRoom == null) {
            game.printLine("There is no previous room.");
        } else {
            game.showArrival(previousRoom);
        }
        return false;
    }
}
```

该方法首先判断玩家输入的命令是否携带多余参数。例如，当玩家输入 `back east` 时，程序给出正确的命令使用提示，并保留原有的移动历史。

当命令格式正确时，通过 `game.getPlayer()` 获取当前玩家对象，并调用 `tryGoBack()` 方法完成回退操作。

根据方法的返回结果进行相应处理。

- 返回 `null` 时，说明玩家没有可用的移动记录，输出 `There is no previous room.`。
- 返回有效的房间对象时，调用 `showArrival()` 方法显示回退后的房间信息。

该命令处理器始终返回 `false`，表示本次命令执行结束后继续运行游戏。

**（5）统一回退后的房间信息显示**

为了使玩家通过正常移动、随机传送及回退等方式进入房间时具有一致的显示效果，在 `Game` 类中提供 `showArrival()` 方法。

```java
void showArrival(final Room room) {
    printLine(room.getLongDescription());
    if (settings.isAutoLookEnabled()) {
        LookHandler.showItems(room, this);
    }
}
```

该方法首先输出当前房间的位置、出口及场景描述。当玩家开启自动查看物品功能时，进一步调用前文实现的 `LookHandler.showItems()` 方法，显示当前房间中的物品信息。

**（6）注册 back 命令**

在 `CommandWords` 类的构造方法中增加 `back` 命令与对应处理器的映射关系。

```java
register("back", new BackHandler());
```

完成注册后，玩家输入 `back` 命令时，程序即可通过统一命令注册表获取对应的 `BackHandler` 对象，执行回退操作。

**（7）移动历史的保存与恢复**

为保证玩家退出游戏并重新读取存档后仍然可以继续回退，在 `Player` 类中提供获取移动历史的方法。

```java
List<Room> getRoomHistory() {
    return List.copyOf(roomHistory);
}
```

创建游戏快照时，将历史栈中的房间对象转换为对应的房间标识，按照原有顺序保存。

```java
GameSnapshot snapshot = new GameSnapshot(player.getName(),
        campus.getRoomId(player.getCurrentRoom()),
        player.getMaxWeightInGrams(),
        player.getRoomHistory().stream()
                .map(campus::getRoomId).toList(),
        player.getItems().stream().map(campus::getItemId).toList(),
        contents, campus.isLockerOpen());
```

读取游戏存档时，根据房间标识重新获取当前校园中的房间对象。

```java
List<Room> history = roomHistory.stream().map(campus::getRoom).toList();
```

随后在 `Player` 类的 `restoreState()` 方法中清空原有移动历史，并按照存档中的顺序恢复历史栈。

```java
roomHistory.clear();
roomHistory.addAll(route);
```

通过保留历史记录的排列顺序，玩家重新加载存档后仍然能够按照保存游戏前的移动路线进行连续回退。

### 5. 增加具有传输功能的房间

#### 5.1 需求分析

根据 `README.md` 中的第四个功能扩充要求，在游戏中增加具有传输功能的房间，每当玩家进入该房间时，系统随机将玩家传送到另一个房间。

结合现有的校园地图及玩家移动机制，将该功能细化为以下几点。

- 在校园地图中增加一个具有随机传送功能的特殊房间。
- 玩家可以通过原有的 `go` 命令进入传送房间，无需增加额外的传送命令。
- 每次进入传送房间时，系统从预先设置的候选房间中随机选择一个目标房间。
- 传送完成后，系统给出传送提示，并显示玩家实际到达的房间信息。
- 随机传送过程中保留玩家的背包物品、负重上限及各个房间的物品状态。
- 玩家完成传送后，可以使用 `back` 命令直接返回传送前所在的房间。
- 保存并重新读取游戏进度时，保留传送后的实际位置及移动历史。

#### 5.2 功能设计

**（1）基于继承与多态的传送房间设计**

传送房间与普通房间具有相同的位置描述、出口及物品管理等基本属性，两者的主要区别在于玩家进入房间时所执行的操作。

考虑到传送房间属于一种特殊的房间，因此采用面向对象程序设计中的继承与多态机制，新建 `TeleportRoom` 类并继承原有的 `Room` 类。

在 `Room` 类中增加 `enter()` 方法，用于获取玩家进入房间后实际到达的位置。普通房间直接返回自身，传送房间则通过重写该方法返回随机选择的目标房间。

两个类的主要区别如下表所示。

| 对比内容 | Room 类 | TeleportRoom 类 |
| --- | --- | --- |
| 房间类型 | 普通房间 | 特殊传送房间 |
| 继承关系 | 父类 | 继承 Room 类 |
| 进入房间时的行为 | 返回当前房间对象 | 随机返回一个目标房间对象 |
| 是否需要候选房间列表 | 否 | 是 |
| 是否使用随机数生成器 | 否 | 是 |
| 玩家能否停留 | 可以 | 进入后立即传送 |

采用这种设计后，玩家的移动逻辑可以统一调用 `enter()` 方法，由具体的房间对象决定玩家最终到达的位置。

**（2）传送房间的位置及目标配置**

在原有校园地图的基础上，将传送房间设置在计算机管理办公室的东侧。玩家从学校正门出发，依次执行 `go south`、`go east` 和 `go east` 即可触发随机传送。

扩充后的校园地图结构如下。

```text
                     north
                       ↑

       pub ─────── outside ─────── theater
                      │
                      │
                     lab ─────── office ──────→ portal
```

传送房间的候选目标配置如下。

| 候选下标 | 房间标识 | 房间名称 | 理论传送概率 |
| :---: | --- | --- | :---: |
| 0 | outside | 学校正门 | 25% |
| 1 | theater | 讲堂 | 25% |
| 2 | pub | 校园酒吧 | 25% |
| 3 | lab | 计算机实验室 | 25% |

由于计算机管理办公室是传送房间的入口所在位置，因此将其排除在候选目标之外，避免玩家触发传送后仍然停留在原来的房间。

同时，禁止将传送房间本身或其他传送房间作为候选目标，避免一次移动过程中出现连续传送的情况。

#### 5.3 功能实现

**（1）扩展 Room 类**

在原有的 `Room` 类中增加 `enter()` 方法，用于表示玩家进入房间时执行的操作。

```java
public Room enter() {
    return this;
}
```

对于普通房间，玩家进入该房间后，实际到达的位置即为当前房间，因此直接使用 `this` 返回当前房间对象。

同时，增加 `canLeadTo()` 方法，用于判断进入该房间后能否到达指定的目标房间。

```java
boolean canLeadTo(final Room destination) {
    return this == destination;
}
```

对于普通房间，只需要判断当前房间对象与目标房间对象是否相同即可。

**（2）创建 TeleportRoom 类**

新建 `TeleportRoom.java` 文件，继承 `Room` 类，并增加候选房间列表及随机数生成器两个成员变量。

```java
public final class TeleportRoom extends Room {

    private final List<Room> destinations;

    private final RandomGenerator random;

    public TeleportRoom(final String roomDescription,
                        final List<Room> candidates,
                        final RandomGenerator generator) {
        super(roomDescription);
        random = Objects.requireNonNull(generator, "generator");
        destinations = List.copyOf(new LinkedHashSet<>(candidates));
        if (destinations.isEmpty()) {
            throw new IllegalArgumentException(
                    "A teleport room needs at least one destination.");
        }

        // 禁止将传送房间设为目标，避免一次移动触发连续传送。
        if (destinations.stream().anyMatch(TeleportRoom.class::isInstance)) {
            throw new IllegalArgumentException(
                    "A teleport room cannot be a destination.");
        }
    }

    @Override
    boolean canLeadTo(final Room destination) {
        return destinations.contains(destination);
    }

    @Override
    public Room enter() {
        return destinations.get(random.nextInt(destinations.size()));
    }
}
```

该类中新增的成员变量及其作用如下。

| 属性名称 | 数据类型 | 属性说明 |
| --- | --- | --- |
| `destinations` | `List<Room>` | 保存随机传送的候选目标房间 |
| `random` | `RandomGenerator` | 生成随机数，用于选择目标房间 |

在构造方法中，首先调用 `super(roomDescription)` 完成父类相关属性的初始化，随后对传入的候选房间列表及随机数生成器进行处理。

```java
random = Objects.requireNonNull(generator, "generator");
destinations = List.copyOf(new LinkedHashSet<>(candidates));
```

其中，`LinkedHashSet` 用于去除候选列表中重复的房间对象，同时保留原有的排列顺序。

例如，当候选列表中存在两个相同的实验室对象和一个讲堂对象时，直接按照列表下标进行随机选择，会导致实验室被选中的概率高于讲堂。通过去重操作，可以避免重复配置对随机传送概率产生影响。

随后使用 `List.copyOf()` 创建不可修改的候选房间列表，防止外部修改原始列表而影响传送房间的正常运行。

**（3）实现随机传送功能**

在 `TeleportRoom` 类中重写父类的 `enter()` 方法。

```java
@Override
public Room enter() {
    return destinations.get(random.nextInt(destinations.size()));
}
```

通过 `destinations.size()` 获取候选房间的数量，调用 `random.nextInt()` 生成对应范围内的随机整数，并将其作为下标从候选房间列表中取得目标房间对象。

当前游戏中共有四个候选房间，因此随机数的取值范围为 0～3。

例如，当生成的随机数为 1 时，程序取得候选列表中的 `theater` 对象，玩家将被传送至讲堂。

由于候选列表中保存的是校园初始化时创建的房间对象，玩家通过传送再次进入某个房间时，仍然能够保留该房间原有的出口及物品状态。例如，玩家已经取走讲堂中的教材，再次被传送至讲堂时，教材不会重新生成。

**（4）将传送房间添加至校园地图**

在 `Campus` 类的构造方法中创建传送房间对象，并指定候选目标房间及随机数生成器。

```java
Room portal = new TeleportRoom("in a teleport room",
        List.of(outside, theater, pub, lab), random);

rooms = Map.of("outside", outside, "theater", theater,
        "pub", pub, "lab", lab, "office", office, "portal", portal);
```

在原有的房间出口配置中增加计算机管理办公室通往传送房间的出口。

```java
outside.setExit("east", theater);
outside.setExit("south", lab);
outside.setExit("west", pub);

theater.setExit("west", outside);

pub.setExit("east", outside);

lab.setExit("north", outside);
lab.setExit("east", office);

office.setExit("west", lab);
office.setExit("east", portal);
```

其中，`portal` 使用父类 `Room` 类型进行声明，实际创建的是 `TeleportRoom` 对象。当程序通过该对象调用 `enter()` 方法时，将执行子类中重写的随机传送逻辑，体现了面向对象程序设计中的多态性。

**（5）修改玩家移动及命令处理逻辑**

在前文实现的 `Player` 类的 `tryMove()` 方法中，通过以下代码获取玩家实际到达的房间。

```java
Room destination = entrance.enter();
roomHistory.push(currentRoom);
currentRoom = destination;
return currentRoom;
```

其中，`entrance` 表示当前移动方向所对应的出口房间，`destination` 表示玩家最终到达的房间。

- 当玩家进入普通房间时，`entrance` 与 `destination` 指向同一个房间对象。
- 当玩家进入传送房间时，`entrance` 指向传送房间，`destination` 指向随机选择的普通房间。

根据上述特点，对 `GoHandler` 类中的移动处理逻辑进行修改。

```java
String direction = command.getSecondWord();
Room entrance = game.getCurrentRoom().getExit(direction);
Room destination = game.tryMove(direction);
if (destination == null) {
    game.printLine("There is no door!");
} else {
    // 比较出口与实际到达的房间，无需再次调用 enter 选择目标。
    if (entrance != null && entrance != destination) {
        game.printLine("Blue light floods the doorway. "
                + "The floor drops away.");
        game.printLine("You have been teleported!");
    }
    game.showArrival(destination);
}
```

当出口房间与实际到达的房间不同时，程序判断本次移动触发了随机传送，并向玩家显示相应的传送提示。

随后调用 `showArrival()` 方法，显示实际到达房间的位置、出口及场景信息。如果玩家开启了自动查看物品功能，还会显示目标房间中的物品列表。

整个移动过程中只调用一次 `enter()` 方法，避免因重复生成随机数导致实际到达位置与显示结果不一致。

**（6）随机传送与连续回退功能的协调**

由于传送房间只作为玩家移动过程中的中转地点，玩家进入后会立即被传送至其他房间，因此在记录移动历史时，只需保存玩家进入传送房间前所在的位置。

以玩家从学校正门出发，经过计算机实验室和计算机管理办公室，最终被随机传送至讲堂为例。

| 操作步骤 | 执行命令 | 当前房间 | 历史栈（栈顶至栈底） |
| :---: | --- | --- | --- |
| 1 | 游戏初始化 | outside | `[]` |
| 2 | `go south` | lab | `[outside]` |
| 3 | `go east` | office | `[lab, outside]` |
| 4 | `go east`（触发传送） | theater | `[office, lab, outside]` |
| 5 | `back` | office | `[lab, outside]` |
| 6 | `back` | lab | `[outside]` |
| 7 | `back` | outside | `[]` |

从上述过程可以看出，传送房间 `portal` 不会被压入历史栈。玩家被传送至讲堂后执行 `back` 命令，可以直接返回计算机管理办公室，避免回退至传送房间时再次触发随机传送。

**（7）随机传送与游戏存档功能的协调**

在游戏存档的恢复过程中，需要检查玩家当前位置及历史移动路线的有效性。由于随机传送允许玩家从计算机管理办公室直接到达其他普通房间，仅通过普通房间的出口关系进行判断，会导致部分合法的移动历史无法通过检查。

因此，在 `Room` 类中增加 `canMoveTo()` 方法。

```java
boolean canMoveTo(final Room destination) {
    for (Room exit : exits.values()) {
        if (exit != null && exit.canLeadTo(destination)) {
            return true;
        }
    }
    return false;
}
```

该方法遍历当前房间的所有出口，通过调用出口房间的 `canLeadTo()` 方法判断能否到达指定的目标房间。

对于传送房间，在 `TeleportRoom` 类中重写该方法。

```java
@Override
boolean canLeadTo(final Room destination) {
    return destinations.contains(destination);
}
```

只要目标房间位于传送房间的候选列表中，即可判定该移动路线有效。

在 `GameSnapshot` 类中，通过 `validateRoute()` 方法对完整的移动历史进行检查。

```java
private void validateRoute(final Campus campus) {
    Room destination = campus.getRoom(currentRoomId);
    for (String id : roomHistory) {
        Room origin = campus.getRoom(id);
        if (!origin.canMoveTo(destination)) {
            throw new IllegalArgumentException("Invalid movement history.");
        }
        destination = origin;
    }
    if (destination != campus.getStartingRoom()) {
        throw new IllegalArgumentException("Invalid starting room.");
    }
}
```

例如，玩家从计算机管理办公室被传送至讲堂后进行存档。重新读取存档时，程序检查讲堂是否属于传送房间允许到达的目标范围，确认移动路线有效后，恢复玩家所在的讲堂及原有的移动历史。

该过程中无需再次执行随机传送操作，从而保证玩家读档后的游戏位置与保存时保持一致。

### 6. 新建独立的 `Player` 类表示玩家

#### 6.1 需求分析

根据 `README.md` 中的第五个功能扩充要求，在游戏中新建独立的 `Player` 类，用于保存玩家的基本信息及游戏过程中的状态，并实现以下功能。

- 保存玩家姓名、当前所在的房间及移动历史。
- 允许玩家携带任意数量的物品，但背包内所有物品的总重量不能超过玩家的负重上限。
- 实现 `take` 命令，允许玩家拾取当前房间内的指定物品。当拾取后会超出负重上限时，给出相应提示。
- 实现 `drop` 命令，允许玩家将背包中的指定物品或全部物品放入当前房间。
- 实现 `items` 命令，分别显示当前房间和玩家背包中的物品清单及总重量。
- 在校园中随机放置一块魔法饼干，玩家拾取后可以通过 `eat cookie` 命令食用，提高自身的负重上限。

第三节中已经为讲堂配置了三支粉笔，为计算机实验室配置了两个 U 盘。考虑到逐件拾取和丢弃同名物品时需要重复输入命令，进一步为 `take` 和 `drop` 命令增加可选的数量参数，支持一次操作多件同名物品。

#### 6.2 功能设计

**（1）玩家类设计**

原版游戏在 `Game` 类中使用 `currentRoom` 记录玩家当前所在的房间。增加背包功能后，玩家从讲堂带走教材，即使随后返回学校正门，教材仍应保留在背包中。此时，房间负责记录留在原地的物品，玩家负责记录随身携带的物品。

因此，将 `currentRoom` 从 `Game` 类移至 `Player` 类，并将玩家姓名、移动历史、背包物品及负重上限封装在同一个玩家对象中。

| 属性名称 | 数据类型 | 属性说明 |
| --- | --- | --- |
| `name` | `String` | 玩家姓名 |
| `currentRoom` | `Room` | 玩家当前所在的房间 |
| `roomHistory` | `Deque<Room>` | 按回退顺序保存玩家经过的房间 |
| `inventory` | `List<Item>` | 按拾取顺序保存背包中的物品 |
| `maxWeightInGrams` | `int` | 玩家当前的负重上限，单位为克 |

玩家的移动及连续回退方法已在第四节中介绍，本节主要说明背包物品的管理及负重限制的实现。

**（2）背包物品的存储及转移**

使用 `ArrayList<Item>` 存储背包物品。该集合可以动态增加容量，并允许存放多个同名的物品对象。游戏对背包的限制体现在总重量上，不额外规定物品件数。

拾取和丢弃物品时，程序在房间与背包之间转移原有的 `Item` 对象。以讲堂中的三支粉笔为例，假设玩家初始背包为空，且在操作过程中没有离开讲堂。

| 执行命令 | 讲堂中的粉笔 | 背包中的粉笔 | 背包总重量 |
| --- | :---: | :---: | ---: |
| 初始状态 | 3 支 | 0 支 | 0 克 |
| `take chalk 3` | 0 支 | 3 支 | 15 克 |
| `drop chalk 2` | 2 支 | 1 支 | 5 克 |
| `take chalk` | 1 支 | 2 支 | 10 克 |
| `drop all` | 3 支 | 0 支 | 0 克 |

当指定数量超过实际数量，或拾取整批物品后会超重时，房间和背包中的物品均保持原状。

**（3）负重上限及魔法饼干设计**

游戏中，玩家需要将教材和实验报告一起带到计算机管理办公室。教材重 650 克，实验报告重 80 克，两者合计 730 克，超过初始负重上限 30 克。

为此，在设计魔法饼干时，将其重量设置为 50 克。玩家即使已经携带教材，只要背包中没有其他物品，剩余的负重额度就刚好能装下这块饼干。

| 操作 | 背包中的物品 | 背包总重量 | 负重上限 |
| --- | --- | ---: | ---: |
| 拾取教材 | 教材 | 650 克 | 700 克 |
| 拾取魔法饼干 | 教材、魔法饼干 | 700 克 | 700 克 |
| 尝试拾取实验报告，提示超重 | 教材、魔法饼干 | 700 克 | 700 克 |
| 食用魔法饼干 | 教材 | 650 克 | 1000 克 |
| 再次拾取实验报告 | 教材、实验报告 | 730 克 | 1000 克 |

食用魔法饼干后，背包中减少了 50 克的物品，同时负重上限增加了 300 克。此时玩家还能携带 350 克的物品，足以装下实验报告。

#### 6.3 功能实现

**（1）创建 Player 类并初始化玩家对象**

在 `Player` 类中提供两个构造方法，分别用于按默认负重上限和指定负重上限创建玩家对象。

```java
public Player(final String playerName, final Room startingRoom) {
    this(playerName, startingRoom, DEFAULT_MAX_WEIGHT);
}

public Player(final String playerName, final Room startingRoom,
              final int limitInGrams) {
    restoreState(playerName, startingRoom, limitInGrams,
            List.of(), List.of());
}
```

其中，`DEFAULT_MAX_WEIGHT` 的值为 700。两个构造方法最终都调用 `restoreState()` 方法完成初始化。创建新玩家时，传入的两个空列表分别表示玩家尚无移动历史，背包中也没有物品。

在 `Game` 类的 `startSession()` 方法中，创建校园地图后，使用用户设置中的玩家姓名和校园起始房间创建玩家对象。

```java
Campus fresh = new Campus(generator);
Player next = new Player(preferences.getPlayerName(),
        fresh.getStartingRoom());
```

将创建的玩家对象赋给 `Game` 类的 `player` 属性后，原有的 `getCurrentRoom()` 方法改为直接获取该玩家所在的房间。

```java
Room getCurrentRoom() {
    return player.getCurrentRoom();
}
```

这样，移动、回退及读档时只需要更新玩家对象中的位置，`look` 和 `items` 等命令就能取得当前房间。

**（2）获取背包物品及计算总重量**

在 `Player` 类中提供以下方法，供命令处理类查询玩家的背包状态。

```java
public List<Item> getItems() {
    return List.copyOf(inventory);
}

public int getMaxWeightInGrams() {
    return maxWeightInGrams;
}

public int getCarriedWeightInGrams() {
    int total = 0;
    for (Item item : inventory) {
        total += item.getWeightInGrams();
    }
    return total;
}
```

`getItems()` 方法返回不可修改的列表副本，防止其他类直接向背包添加物品而绕过负重检查。

`getCarriedWeightInGrams()` 方法遍历背包中的物品并累加重量。这样，在拾取、丢弃物品或食用魔法饼干后，下一次查询得到的总重量就会随背包内容一起变化，无需在多个方法中分别维护一个总重量变量。

**（3）解析物品数量及选取同名物品**

将原有的 `take <item>` 和 `drop <item>` 命令格式扩充为 `take <item> [count]` 和 `drop <item> [count]`。`Parser` 类读取第三个单词后，将其交给 `Command` 类处理。

```java
Command(final String firstWord, final String argument,
        final String count) {
    commandWord = firstWord;
    secondWord = argument;
    extraWords = count != null;
    quantity = extraWords ? parseCount(count) : 1;
}

private static int parseCount(final String count) {
    if (!count.matches("[1-9][0-9]*")) {
        return 0;
    }
    try {
        return Integer.parseInt(count);
    } catch (NumberFormatException overflow) {
        return 0;
    }
}
```

省略数量时，`quantity` 默认为 1。当数量为零、负数、带前导零的数字或超出 `int` 的取值范围时，程序将数量标记为 0，由相应的命令处理类提示正确用法。

由于拾取和丢弃物品时都需要按名称查找指定数量的物品，因此在 `Player` 类中提取公共方法 `select()`。

```java
private List<Item> select(final List<Item> source, final String itemName,
                          final int count) {
    if (count <= 0 || count > source.size()) {
        return List.of();
    }
    List<Item> batch = source.stream()
            .filter(item -> item.getName().equals(itemName))
            .limit(count).toList();
    return batch.size() == count ? batch : List.of();
}
```

该方法按照物品在原列表中的排列顺序筛选同名物品，并通过 `limit(count)` 限制选取的数量。只有找到的物品数量与指定数量相等时，才返回选中的物品列表。

例如，玩家背包中只有两支粉笔时，输入 `drop chalk 3`，方法会返回空列表，两支粉笔仍然保留在背包中。

**（4）实现 `take` 命令**

在 `TakeHandler` 类中，确认玩家指定了物品名称后，检查数量参数并调用玩家对象的 `takeItems()` 方法。

```java
int count = command.getQuantity();
if (count == 0) {
    game.printLine("Type 'take <item> [count]'.");
    return false;
}

Player player = game.getPlayer();
String name = command.getSecondWord();
Player.TakeResult result = player.takeItems(name, count);
```

`Player` 类中的拾取逻辑如下。

```java
TakeResult takeItems(final String itemName, final int count) {
    List<Item> batch = select(currentRoom.getItems(), itemName, count);
    if (batch.isEmpty()) {
        return TakeResult.NOT_FOUND;
    }
    long total = batch.stream().mapToLong(Item::getWeightInGrams).sum();
    if (total > maxWeightInGrams - getCarriedWeightInGrams()) {
        return TakeResult.TOO_HEAVY;
    }
    batch.forEach(currentRoom::removeItem);
    inventory.addAll(batch);
    return TakeResult.TAKEN;
}
```

程序先检查当前房间内是否有足够数量的指定物品，再使用 `long` 类型计算整批物品的总重量。只有两项检查均通过后，才将这些物品从房间移入背包。

`TakeHandler` 根据 `takeItems()` 返回的枚举值给出相应提示。

| 返回值 | 含义 |
| --- | --- |
| `TAKEN` | 拾取成功，显示物品名称，批量拾取时同时显示数量 |
| `NOT_FOUND` | 房间内没有该物品或物品数量不足 |
| `TOO_HEAVY` | 拾取后会超重，提示玩家当前的负重上限 |

这里使用 `>` 判断是否超重，因此允许物品总重量刚好达到负重上限。

例如，玩家携带一个 40 克的文件夹和一本 650 克的教材时，背包还可以装 10 克的物品。在讲堂输入 `take chalk 3`，三支粉笔共重 15 克，系统提示超重，三支粉笔全部留在讲堂。改为输入 `take chalk 2`，两支粉笔共重 10 克，拾取成功。

**（5）实现 `drop` 及 `drop all` 命令**

在 `Player` 类中分别提供 `dropItems()` 和 `dropAllItems()` 方法。

```java
boolean dropItems(final String itemName, final int count) {
    List<Item> batch = select(inventory, itemName, count);
    for (Item item : batch) {
        inventory.remove(item);
        currentRoom.addItem(item);
    }
    return !batch.isEmpty();
}

public int dropAllItems() {
    int count = inventory.size();
    for (Item item : inventory) {
        currentRoom.addItem(item);
    }
    inventory.clear();
    return count;
}
```

`dropItems()` 复用前面的 `select()` 方法，从背包中选取指定数量的物品，再逐件移入玩家当前所在的房间。`dropAllItems()` 将所有随身物品放入当前房间后清空背包，并返回本次丢弃的物品数量。

例如，玩家在讲堂拾取教材，返回学校正门后执行 `drop book`，教材就会留在学校正门。玩家回到讲堂后，使用 `look` 也不会再看到这本教材。

由于 `all` 已经表示全部物品，`DropHandler` 还需要单独检查该参数后面是否存在多余内容。

```java
String name = command.getSecondWord();
int count = command.getQuantity();
if (count == 0 || ("all".equals(name) && command.hasExtraWords())) {
    game.printLine("Type 'drop <item> [count]' or 'drop all'.");
    return false;
}
```

当玩家误输入 `drop all 2` 时，程序会在调用 `dropAllItems()` 之前返回，避免意外清空背包。

**（6）实现 `items` 命令**

新建 `ItemsHandler` 类，在 `execute()` 方法中分别获取当前房间和玩家对象，依次输出两份物品清单。

```java
@Override
public boolean execute(final Command command, final Game game) {
    if (command.hasSecondWord()) {
        game.printLine("Type 'items' without an argument.");
        return false;
    }

    Room room = game.getCurrentRoom();
    Player player = game.getPlayer();

    game.printLine("Room items:");
    printItems(game, room.getItems(), "There are no items here.");
    game.printLine("Room total: " + room.getTotalItemWeightInGrams()
            + " g");

    game.printLine("Backpack items:");
    printItems(game, player.getItems(), "Your backpack is empty.");
    game.printLine("Backpack total: " + player.getCarriedWeightInGrams()
            + " g (limit: " + player.getMaxWeightInGrams() + " g)");
    return false;
}
```

其中，`printItems()` 方法复用第三节中的 `ItemList.show()` 方法，将显示物品详细描述的参数设置为 `false`。玩家可以通过 `look` 阅读物品描述，通过 `items` 对照房间和背包中的物品数量及重量。

以上述拾取两支粉笔后的情况为例，本次游戏的魔法饼干位于其他房间，在讲堂中输入 `items`，输出结果如下。

```text
Room items:
- chalk (5 g)
- microphone (160 g)
Room total: 165 g
Backpack items:
- folder (40 g)
- book (650 g)
- chalk x2 (5 g each, 10 g total)
Backpack total: 700 g (limit: 700 g)
```

三支粉笔中，一支留在讲堂，两支放入背包。背包总重量刚好达到 700 克，与前面的计算结果一致。

**（7）随机放置魔法饼干并实现 `eat cookie` 命令**

在 `Campus` 类中，使用第三节介绍的 `Item.createMagicCookie()` 方法创建魔法饼干，并在初始化校园地图时随机选择一个房间放置该物品。

```java
List<Room> candidates = List.of(theater, pub, lab, office);
Room cookieRoom = candidates.get(random.nextInt(candidates.size()));
cookieRoom.addItem(cookie);
```

魔法饼干可能出现在讲堂、校园酒吧、计算机实验室或计算机管理办公室。随机选择仅在初始化校园地图时执行，玩家重复进入同一个房间不会生成新的饼干。

玩家输入 `eat cookie` 后，`EatHandler` 检查命令参数，并调用 `Player` 类中的 `eatCookie()` 方法。

```java
public EatResult eatCookie() {
    Iterator<Item> iterator = inventory.iterator();
    while (iterator.hasNext()) {
        if (iterator.next().isMagicCookie()) {
            if (maxWeightInGrams > Integer.MAX_VALUE - COOKIE_BONUS) {
                return EatResult.LIMIT_REACHED;
            }
            iterator.remove();
            maxWeightInGrams += COOKIE_BONUS;
            return EatResult.EATEN;
        }
    }
    return EatResult.NOT_CARRIED;
}
```

程序使用迭代器遍历背包，通过 `isMagicCookie()` 判断物品是否为魔法饼干。即使背包中有一件名为 `cookie` 的普通物品，程序也会跳过它，继续查找真正的魔法饼干。

找到魔法饼干后，程序先检查增加负重上限是否会导致整数溢出，再调用 `iterator.remove()` 移除饼干，将负重上限增加 `COOKIE_BONUS` 所规定的 300 克。如果玩家尚未拾取饼干，或已经将其食用，再次执行该命令时会返回 `NOT_CARRIED`，负重上限保持不变。

**（8）注册物品管理命令**

在 `CommandWords` 类的构造方法中，将新增的四个命令及其处理类注册到命令表中。

```java
register("take", new TakeHandler());
register("drop", new DropHandler());
register("items", new ItemsHandler());
register("eat", new EatHandler());
```

其中，`drop all` 和 `drop chalk 2` 都交给 `DropHandler` 处理，`eat cookie` 则由 `EatHandler` 处理。各命令处理类负责参数检查和结果提示，物品转移及负重判断统一由 `Player` 类完成。

### 7. 实现游戏胜利条件

#### 7.1 需求分析

原版 World of Zuul 允许玩家在各个房间之间自由移动，但没有明确的任务目标。玩家即使探索完所有房间，也只能通过 `quit` 命令主动退出游戏。

结合校园场景及前面实现的物品管理功能，为游戏设计一项提交实验报告的任务。玩家需要找到讲堂中的教材和计算机实验室中的实验报告，将两件物品一起带到计算机管理办公室，并输入 `submit` 命令完成任务。

具体功能需求如下。

- 游戏启动时向玩家说明任务目标，玩家也可以通过 `help` 命令再次查看。
- 玩家必须在计算机管理办公室提交任务，且提交时背包中必须同时存放指定的教材和实验报告。
- 玩家集齐物品或进入办公室后仍可继续探索，只有主动输入 `submit` 命令才进行胜利判定。
- 提交失败时，系统说明提交地点错误或缺少的任务物品，保留当前游戏进度，允许玩家再次提交。
- 提交成功时，显示胜利信息并结束游戏。

#### 7.2 功能设计

**（1）任务流程设计**

以学校正门为起点，向东进入讲堂可以找到教材，向南进入计算机实验室可以找到实验报告。提交任务的地点设在计算机实验室东侧的管理办公室。

两件任务物品共重 730 克，超过玩家初始的 700 克负重上限。因此，玩家还需要在校园中寻找魔法饼干。玩家既可以逐个房间搜索，也可以利用黄铜钥匙打开校园酒吧中的储物柜，根据指南针提供的线索找到饼干。

游戏允许玩家自行安排探索顺序。例如，玩家可以先找到并食用魔法饼干，再收集教材和实验报告，也可以先取走教材，利用剩余的 50 克负重额度携带饼干。

由于第六节中的背包管理功能已经限制了玩家能够携带的物品总重量，胜利判定时只需检查提交地点及随身物品，无需额外记录玩家是否吃过饼干，也无需限制两件物品的拾取顺序。

**（2）胜利条件判定结果设计**

如果仅使用一个 `boolean` 类型的返回值表示提交是否成功，玩家提交失败后，命令处理类还需重新检查当前位置和背包内容，才能给出具体的失败原因。

因此，新建 `WinCondition` 类，并在该类中定义枚举类型 `Result`，将胜利条件的检查结果划分为以下五种情况。

| 玩家所在位置 | 携带教材 | 携带实验报告 | 判定结果 | 处理方式 |
| --- | :---: | :---: | --- | --- |
| 办公室以外的房间 | 任意 | 任意 | `WRONG_ROOM` | 提示正确的提交地点 |
| 办公室 | 否 | 否 | `MISSING_BOTH` | 提示缺少教材和实验报告 |
| 办公室 | 否 | 是 | `MISSING_BOOK` | 提示缺少教材 |
| 办公室 | 是 | 否 | `MISSING_REPORT` | 提示缺少实验报告 |
| 办公室 | 是 | 是 | `READY` | 显示胜利信息，结束游戏 |

判定时优先检查玩家所在的位置。例如，玩家在讲堂中输入 `submit`，系统会先提示前往计算机管理办公室。到达办公室后再次提交，系统再根据背包中的物品给出相应提示。

#### 7.3 功能实现

**（1）增加游戏任务提示**

在 `Game` 类中新增 `showGoal()` 方法，统一输出任务物品、提交地点及获胜方式。

```java
void showGoal() {
    printLine("Bring the book and report to the computing admin office.");
    printLine("With both in your backpack, type 'submit' to win.");
}
```

在游戏启动时，`printWelcome()` 方法调用 `showGoal()` 显示任务目标。当玩家输入 `help` 命令时，`HelpHandler` 再次调用该方法，并补充办公室所在的方向以及查找物品、使用储物柜和食用魔法饼干的方法。

**（2）创建 WinCondition 类**

在 `WinCondition` 类中定义枚举类型 `Result`，表示前面设计的五种判定结果。

```java
enum Result {
    WRONG_ROOM,
    MISSING_BOTH,
    MISSING_BOOK,
    MISSING_REPORT,
    READY
}
```

通过三个成员变量分别保存本局游戏中的计算机管理办公室、教材和实验报告对象。

```java
private final Room office;
private final Item book;
private final Item report;

WinCondition(final Room destination, final Item textbook,
             final Item labReport) {
    office = Objects.requireNonNull(destination, "destination");
    book = Objects.requireNonNull(textbook, "textbook");
    report = Objects.requireNonNull(labReport, "labReport");
    if (book == report) {
        throw new IllegalArgumentException(
                "The book and report must be different items.");
    }
}
```

构造方法通过 `Objects.requireNonNull()` 检查传入的房间及物品对象，并判断教材和实验报告是否指向同一个对象，保证任务需要两件不同的物品。

在 `Campus` 类中完成房间和物品的初始化后，使用已经创建的对象设置本局游戏的胜利条件。

```java
winCondition = new WinCondition(office, book, report);
```

这样，讲堂中最初放置的教材、玩家拾取后存入背包的教材以及胜利条件中指定的教材，均为同一个 `Item` 对象。

**（3）实现胜利条件检查方法**

在 `WinCondition` 类中新增 `check()` 方法，根据玩家当前所在的房间及背包中的物品判断能否完成任务。

```java
Result check(final Player player) {
    if (player.getCurrentRoom() != office) {
        return Result.WRONG_ROOM;
    }

    boolean hasBook = false;
    boolean hasReport = false;
    for (Item item : player.getItems()) {
        if (item == book) {
            hasBook = true;
        } else if (item == report) {
            hasReport = true;
        }
    }

    if (!hasBook && !hasReport) {
        return Result.MISSING_BOTH;
    }
    if (!hasBook) {
        return Result.MISSING_BOOK;
    }
    if (!hasReport) {
        return Result.MISSING_REPORT;
    }
    return Result.READY;
}
```

该方法首先判断玩家当前所在的房间是否为本局游戏指定的办公室。若位置正确，则遍历玩家背包，使用 `hasBook` 和 `hasReport` 分别记录是否找到两件任务物品。

其中，`item == book` 和 `item == report` 比较的是对象引用。第三节中已经说明，游戏允许多件物品具有相同的名称。因此，即使存在另一件名称同样为 `book` 的普通物品，也不能用来代替任务指定的教材。

每次调用 `check()` 方法时，两个局部变量都会重新初始化。玩家曾经拾取教材，随后又将其丢弃，即使教材就放在办公室内，提交时仍会得到 `MISSING_BOOK` 的判定结果。重新拾取后即可再次提交。

**（4）实现 `submit` 命令**

在 `Game` 类中提供 `checkWinCondition()` 方法，获取当前校园对应的胜利条件，并传入当前玩家对象。

```java
WinCondition.Result checkWinCondition() {
    return campus.getWinCondition().check(getPlayer());
}
```

新建 `SubmitHandler` 类，实现 `CommandHandler` 接口，并在 `CommandWords` 类的构造方法中注册该命令。

```java
register("submit", new SubmitHandler());
```

在 `SubmitHandler` 类的 `execute()` 方法中检查命令参数，并根据胜利条件的判定结果显示相应信息。

```java
@Override
public boolean execute(final Command command, final Game game) {
    if (command.hasSecondWord()) {
        game.printLine("Type 'submit' without an argument.");
        return false;
    }

    WinCondition.Result result = game.checkWinCondition();
    switch (result) {
        case WRONG_ROOM:
            game.printLine("You can only submit in the "
                    + "computing admin office.");
            break;
        case MISSING_BOTH:
            game.printLine("You need both the book and the report "
                    + "in your backpack.");
            break;
        case MISSING_BOOK:
            game.printLine("You still need the book.");
            break;
        case MISSING_REPORT:
            game.printLine("You still need the report.");
            break;
        case READY:
            game.printLine("The clerk stamps your report "
                    + "just as the bell rings.");
            game.printLine("You submit the book and the report. You win!");
            return true;
        default:
            throw new IllegalStateException(
                    "Unexpected submission result: " + result);
    }
    return false;
}
```

`submit` 命令无需指定物品名称。当玩家输入 `submit book` 时，程序提示正确用法并返回 `false`，玩家可以重新输入命令。

当判定结果为 `READY` 时，`execute()` 方法输出胜利信息并返回 `true`。该返回值由 `Game` 类的 `processCommand()` 方法传递给游戏主循环中的 `finished` 变量，使循环结束。其他四种判定结果均返回 `false`，游戏继续运行。

以玩家已经携带教材和实验报告进入办公室为例，先将实验报告放在地上尝试提交，再重新拾取并提交，运行结果如下。

```text
> drop report
You drop the report.
> submit
You still need the report.
> take report
You take the report.
> submit
The clerk stamps your report just as the bell rings.
You submit the book and the report. You win!
```

两次提交时玩家都在办公室内。第一次提交时，实验报告属于房间物品。重新拾取后，实验报告回到背包中，第二次提交成功。

**（5）读档后的胜利判定及通关处理**

胜利条件通过对象引用识别房间和物品，而玩家重新启动游戏后，程序会创建新的校园地图及物品对象。因此，读档时需要根据存档中的标识找到本局游戏对应的对象。

在 `GameSnapshot` 类的 `restore()` 方法中，通过以下代码恢复房间及物品的引用。

```java
Room location = campus.getRoom(currentRoomId);
List<Room> history = roomHistory.stream().map(campus::getRoom).toList();
List<Item> carried = inventory.stream().map(campus::getItem).toList();
```

例如，玩家携带教材和实验报告在计算机实验室存档，重新启动游戏并读档后，程序根据物品标识从当前 `Campus` 对象中取得教材和实验报告。此时背包中的两件物品仍能通过 `WinCondition` 类的引用检查，玩家向东进入办公室后即可提交任务。

此外，玩家主动输入 `quit` 时，`QuitHandler` 会尝试自动保存当前进度。玩家成功提交任务时，`SubmitHandler` 显示胜利信息后直接结束游戏，保留上一次自动存档。下次启动游戏时，仍可通过 `continue` 命令恢复该存档。

### 8. 增加数据库功能，保存游戏状态和用户设置

#### 8.1 需求分析

假设玩家已经打开了校园酒吧中的储物柜，找到了魔法饼干，并将教材放入背包。如果游戏进度只保存在内存中，退出程序后，玩家下次启动游戏时就需要重新完成上述操作。

根据 `README.md` 中的第八个功能扩充要求，为游戏增加数据库功能，保存游戏状态和用户设置。结合单人游戏的实际使用场景，将需求细化为以下几点。

- 实现 `save` 和 `load` 命令，支持默认存档及自定义名称的存档，允许玩家保存多个阶段的游戏进度。
- 保存玩家姓名、当前位置、移动历史、背包物品、负重上限、各房间的物品分布及储物柜的开锁状态。
- 实现 `name`、`autolook` 和 `settings` 命令，支持修改玩家姓名、设置是否自动查看房间物品及查询当前设置。
- 实现本地账号的注册、登录及退出，使不同玩家能够在同一台计算机上独立保存游戏进度和用户设置。
- 实现 `saves` 和 `continue` 命令，支持查看存档列表及继续上一次自动保存的游戏。
- 同名存档覆盖失败时保留原有存档，读档失败时保留当前游戏进度。

#### 8.2 功能设计

**（1）游戏存档与用户设置的划分**

例如，玩家使用姓名 Lin 保存了一局游戏，随后将新游戏的默认姓名修改为 Bo，并开启自动查看物品功能。此时读取之前的存档，应当恢复存档中的玩家姓名 Lin，同时保留后来设置的默认姓名 Bo 和自动查看物品的开关状态。

因此，根据数据的作用范围，将需要保存的信息划分为以下三类。

| 数据类别 | 保存内容 | 作用范围 |
| --- | --- | --- |
| 游戏存档 | 玩家状态、移动历史、物品分布及储物柜状态 | 某一份游戏进度 |
| 用户设置 | 新游戏的默认姓名、自动查看物品的开关状态 | 当前游客或本地账号下的各局游戏 |
| 本地账号 | 账号名、个人数据库标识及口令验证信息 | 用于登录及确定玩家使用的数据库 |

游戏默认以游客身份启动，游客的游戏存档、用户设置及本地账号索引保存在 `data/zuul.db` 中。每个注册账号使用独立的 `profile-<UUID>.db` 文件保存自己的游戏进度和设置。

例如，游客和两个不同的本地账号均可使用 `save day` 保存游戏。由于三者使用的数据库文件不同，读取 `day` 时只能取得当前身份下的存档。

**（2）数据库表结构设计**

考虑到本游戏主要在本地计算机上运行，采用 SQLite 数据库存储游戏数据，通过 JDBC 完成数据库的连接及读写操作。当前数据库共设计六张数据表。

| 数据表 | 主要字段 | 作用 |
| --- | --- | --- |
| `game_save` | `slot`、`player_name`、`current_room_id`、`max_weight`、`world_version`、`locker_open`、`saved_at` | 保存存档名称、玩家基本状态、游戏内容版本、储物柜状态及保存时间 |
| `saved_room` | `slot`、`room_id` | 记录该存档包含的全部房间，包括没有物品的房间 |
| `room_history` | `slot`、`position`、`room_id` | 按回退顺序保存玩家的移动历史 |
| `item_location` | `slot`、`item_id`、`room_id`、`position` | 记录每件物品的位置及排列顺序 |
| `user_setting` | `setting_key`、`setting_value` | 保存用户设置项及其对应的值 |
| `local_account` | `username`、`profile_id`、`salt`、`verifier` | 保存账号名、个人数据库标识、随机盐及口令验证值 |

其中，`game_save` 表以存档名称 `slot` 为主键，`saved_room`、`room_history` 和 `item_location` 表通过 `slot` 区分不同存档中的数据。

`room_history` 表使用 `(slot, position)` 作为联合主键。由于玩家在探索过程中可能多次经过同一个房间，使用位置序号可以保留重复经过的房间及其先后顺序。

**（3）同名物品的保存方式**

第三节中为讲堂内的三支粉笔分别分配了 `chalk_1`、`chalk_2` 和 `chalk_3` 三个标识。虽然玩家操作时统一使用名称 `chalk`，保存游戏时仍需要区分每一支粉笔所在的位置。

以玩家从学校正门出发，依次执行以下命令为例。

```text
name Lin
go east
take chalk 3
drop chalk 2
save trip
```

本次游戏中，魔法饼干位于其他房间。保存后，`item_location` 表中与三支粉笔对应的记录如下。

| slot | item_id | room_id | position |
| --- | --- | --- | ---: |
| trip | chalk_1 | theater | 2 |
| trip | chalk_2 | theater | 3 |
| trip | chalk_3 | `NULL` | 0 |

其中，`room_id` 为 `NULL` 表示物品位于玩家背包中。`position` 从 0 开始，分别记录物品在所属房间或背包中的排列顺序。

由于讲堂中还留有教材和麦克风，重新放回的两支粉笔排在它们后面，位置序号分别为 2 和 3。第三支粉笔是背包中的第一件物品，其位置序号为 0。

#### 8.3 功能实现

**（1）引入 SQLite JDBC 驱动并初始化数据库**

在 `pom.xml` 文件中增加 SQLite JDBC 驱动的运行时依赖。

```xml
<dependency>
    <groupId>org.xerial</groupId>
    <artifactId>sqlite-jdbc</artifactId>
    <version>3.55.0.0</version>
    <scope>runtime</scope>
</dependency>
```

新建 `GameDatabase` 类，在 `openConnection()` 方法中创建数据库文件所在的目录，并通过以下代码建立数据库连接。

```java
String url = "jdbc:sqlite:" + file.toUri().toASCIIString();
Connection connection = DriverManager.getConnection(url);
```

建立连接后，程序执行 `PRAGMA foreign_keys = ON` 启用外键检查，并读取 `application_id` 和 `user_version`，分别用于识别本游戏的数据库及判断当前表结构版本。

首次连接空数据库时，调用 `prepareSchema()` 方法创建数据表及索引。以物品位置表为例，其建表语句及背包物品顺序索引如下。

```java
private static final String CREATE_ITEM = String.join(" ",
        "CREATE TABLE item_location (",
        "slot TEXT NOT NULL REFERENCES game_save(slot) ON DELETE CASCADE,",
        "item_id TEXT NOT NULL CHECK (length(trim(item_id)) > 0),",
        "room_id TEXT,",
        "position INTEGER NOT NULL CHECK (position >= 0),",
        "PRIMARY KEY (slot, item_id),",
        "UNIQUE (slot, room_id, position),",
        "FOREIGN KEY (slot, room_id)",
        "REFERENCES saved_room(slot, room_id) ON DELETE CASCADE",
        ") STRICT");

private static final String CREATE_INVENTORY_INDEX = String.join(" ",
        "CREATE UNIQUE INDEX inventory_order",
        "ON item_location(slot, position) WHERE room_id IS NULL");
```

联合主键 `(slot, item_id)` 限制同一份存档中的每件物品只能出现一次，避免一支粉笔同时出现在房间和背包中。

对于房间中的物品，通过 `UNIQUE (slot, room_id, position)` 约束同一房间中的物品位置。由于背包物品的 `room_id` 为 `NULL`，另外建立 `inventory_order` 唯一索引，避免同一份存档中的两件背包物品占用相同的序号。

**（2）创建游戏状态快照**

游戏运行时，玩家所在的位置由 `Room` 对象表示，背包中保存的是 `Item` 对象。为了在重新启动游戏后找到相应的房间和物品，保存前需要将这些对象转换为第三节中建立的固定标识。

新建 `GameSnapshot` 类，通过 `capture()` 方法获取当前游戏状态。

```java
static GameSnapshot capture(final Campus campus, final Player player) {
    Map<String, List<String>> contents = new HashMap<>();
    for (String id : campus.getRoomIds()) {
        contents.put(id, campus.getRoom(id).getItems().stream()
                .map(campus::getItemId).toList());
    }
    GameSnapshot snapshot = new GameSnapshot(player.getName(),
            campus.getRoomId(player.getCurrentRoom()),
            player.getMaxWeightInGrams(),
            player.getRoomHistory().stream()
                    .map(campus::getRoomId).toList(),
            player.getItems().stream().map(campus::getItemId).toList(),
            contents, campus.isLockerOpen());
    snapshot.validate(campus);
    return snapshot;
}
```

该方法首先遍历校园中的所有房间，记录每个房间内的物品标识。随后获取玩家姓名、当前房间标识、负重上限、移动历史、背包物品及储物柜状态，构造一份完整的游戏快照。

例如，玩家在酒吧打开储物柜后将钥匙放在地上，此时钥匙的位置记录在房间物品列表中，储物柜是否已经打开则由 `lockerOpen` 单独记录。读档后即使玩家没有携带钥匙，也能再次查看已经打开的储物柜。

**（3）实现 `save` 命令及同名存档覆盖**

`save` 和 `load` 命令均允许省略存档名称，因此提取两者的公共参数处理逻辑，创建抽象类 `SlotHandler`，由 `SaveHandler` 和 `LoadHandler` 继承该类。

```java
@Override
public final boolean execute(final Command command, final Game game) {
    if (!command.hasSecondWord() && !command.hasExtraWords()) {
        handleSlot(Game.DEFAULT_SLOT, game);
    } else if (command.hasValidNameArgument()) {
        handleSlot(command.getSecondWord(), game);
    } else {
        String word = command.getCommandWord();
        game.printLine("Type '" + word + "' or '" + word + " <name>'. "
                + "Use one word without hidden spaces.");
    }
    return false;
}
```

当玩家未指定存档名称时，使用 `Game.DEFAULT_SLOT` 对应的默认名称 `default`。指定名称时，通过 `hasValidNameArgument()` 检查参数，避免使用多个单词或包含不可见空格的存档名称。

执行 `save trip` 时，`SaveHandler` 调用 `Game` 类的 `saveGame()` 方法创建快照，再交给 `SnapshotStore` 类完成写入。

```java
void save(final GameSnapshot snapshot) throws SQLException {
    Objects.requireNonNull(snapshot, "snapshot");
    inTransaction(connection -> {
        replaceSave(connection, snapshot);
        writeRooms(connection, snapshot);
        writeHistory(connection, snapshot.getRoomHistory());
        return null;
    });
}
```

上述三个写入方法分别完成以下操作。

| 方法名称 | 具体操作 |
| --- | --- |
| `replaceSave()` | 删除原有的同名存档记录，写入新的玩家状态、游戏内容版本、储物柜状态及保存时间 |
| `writeRooms()` | 写入房间清单、各房间中的物品及玩家背包中的物品 |
| `writeHistory()` | 按回退顺序写入移动历史 |

覆盖同名存档时，如果删除旧记录后立即提交，随后写入物品或移动历史时发生异常，就可能导致原有存档丢失。因此，将上述操作放在同一个数据库事务中执行。

```java
private <T> T inTransaction(final Operation<T> operation)
        throws SQLException {
    try (Connection connection = database.openConnection()) {
        connection.setAutoCommit(false);
        try {
            T result = operation.run(connection);
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException error) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                error.addSuppressed(rollbackError);
            }
            throw error;
        }
    }
}
```

通过 `setAutoCommit(false)` 关闭自动提交，全部操作成功后调用 `commit()` 提交事务。若写入过程中出现异常，则调用 `rollback()` 回滚事务，撤销本次删除及写入操作。

**（4）实现 `load` 命令及游戏状态恢复**

在 `Game` 类中新增 `loadGame()` 方法，根据指定的存档名称读取游戏快照。

```java
boolean loadGame(final String slot) throws SQLException {
    SnapshotStore store = new SnapshotStore(database, slot);
    Optional<GameSnapshot> snapshot = store.load();
    if (snapshot.isPresent()) {
        restoreSnapshot(snapshot.get());
        checkpoint = AUTO_SLOT.equals(slot) ? snapshot.get() : null;
    }
    return snapshot.isPresent();
}
```

`SnapshotStore` 使用 JDBC 预编译语句查询对应的存档记录。如果该存档不存在，则返回 `Optional.empty()`。找到存档后，继续读取房间清单、移动历史及物品位置，并根据 `position` 恢复原有顺序。

在恢复快照之前，程序需要检查移动路线、物品归属及负重状态是否正确。以物品归属检查为例，首先将校园中所有物品的标识放入 `remaining` 集合，再依次检查背包及各房间中的物品。

```java
private static void checkItems(final List<String> ids,
                               final Set<String> remaining) {
    for (String id : ids) {
        if (!remaining.remove(id)) {
            throw new IllegalArgumentException(
                    "Unknown or duplicate item: " + id);
        }
    }
}
```

每检查到一件物品，就从集合中移除其标识。如果移除失败，说明该物品标识不存在，或已在其他位置出现过。

检查结束后，正常情况下只有已被食用的魔法饼干可以不出现在任何位置。程序据此核对玩家的负重上限。

```java
int limit = Player.DEFAULT_MAX_WEIGHT;
for (String id : remaining) {
    if (!campus.getItem(id).isMagicCookie()) {
        throw new IllegalArgumentException("Missing item: " + id);
    }
    limit += Player.COOKIE_BONUS;
}
if (maxWeightInGrams != limit) {
    throw new IllegalArgumentException("Inconsistent weight limit.");
}
```

例如，存档中仍能找到魔法饼干，但玩家的负重上限已经达到 1000 克，说明两项数据相互矛盾，程序将拒绝恢复该存档。

检查通过后，按照第七节介绍的方法取得当前校园中的房间及物品对象，恢复玩家状态、房间物品分布和储物柜状态。最后调用 `showArrival()` 显示玩家读档后所在的房间。

**（5）实现用户设置的保存与读取**

新建 `UserSettings` 类，保存新游戏的默认玩家姓名和自动查看房间物品的开关状态。初始姓名为 `Player`，自动查看功能默认关闭。

在 `SettingsStore` 类中，将两项设置分别以 `player_name` 和 `auto_look` 为键写入 `user_setting` 表。

```java
private void writeSetting(final String key, final String value)
        throws SQLException {
    String sql = "INSERT INTO user_setting (setting_key, setting_value) "
            + "VALUES (?, ?) ON CONFLICT(setting_key) DO UPDATE SET "
            + "setting_value = excluded.setting_value";
    try (Connection connection = database.openConnection();
         PreparedStatement update = connection.prepareStatement(sql)) {
        update.setString(1, key);
        update.setString(2, value);
        if (update.executeUpdate() != 1) {
            throw new SQLException("Expected to save one setting.");
        }
    }
}
```

当设置项不存在时，执行插入操作。当相同的 `setting_key` 已经存在时，更新该项的值。因此，玩家修改姓名时不会影响自动查看物品的设置。

玩家输入 `autolook on` 后，移动、回退或读档成功时，`Game.showArrival()` 会调用第三节中的 `LookHandler.showItems()` 方法，自动列出当前房间内的物品。输入 `autolook off` 后，仍可通过 `look` 主动查看物品。

在 `Game` 类中，修改玩家姓名的方法如下。

```java
void changePlayerName(final String name) throws SQLException {
    UserSettings updated = new UserSettings(
            name, settings.isAutoLookEnabled());
    settingsStore.savePlayerName(updated.getPlayerName());
    player.rename(updated.getPlayerName());
    settings = updated;
}
```

程序先保存新的默认姓名，写入成功后再更新当前玩家姓名及内存中的用户设置。若数据库写入失败，当前姓名仍保持原值。

在前面的例子中，玩家以 Lin 的姓名保存了 `trip`。随后执行 `name Bo` 和 `autolook on`，退出并重新启动游戏。此时执行 `load trip`，再输入 `settings`，输出结果如下。

```text
Current player: Lin
Name for new games: Bo
Auto-look: on
```

其中，当前姓名 Lin 来自 `trip` 存档，默认姓名 Bo 和自动查看物品的开关状态来自 `user_setting` 表。这样，读取较早的游戏进度时仍能保留玩家最近修改的设置。

**（6）实现本地账号管理及存档隔离**

在原有游客模式的基础上，增加 `register`、`login` 和 `logout` 三个命令，统一由 `AccountHandler` 类处理。

玩家输入 `register 小林` 后，程序另起一行提示输入口令。注册时，`AccountStore` 为账号生成唯一的 `profile_id` 和独立的随机盐，使用 `PBKDF2WithHmacSHA256` 计算口令验证值，将账号信息写入 `local_account` 表。注册完成后，玩家仍处于游客模式，需要通过 `login` 命令登录。

玩家输入 `login 小林` 并提供口令后，程序根据账号名读取对应记录，使用其中的随机盐重新计算口令验证值。

```java
byte[] actual = derive(secret, row.getBytes("salt"));
boolean valid = MessageDigest.isEqual(actual,
        row.getBytes("verifier"));
Arrays.fill(actual, (byte) 0);
if (!valid) {
    return Optional.empty();
}
UUID id = UUID.fromString(row.getString("profile_id"));
return Optional.of(registry.profile(id));
```

验证通过后，根据该账号的 `profile_id` 获取对应的个人数据库。

```java
GameDatabase profile(final UUID id) {
    Objects.requireNonNull(id, "id");
    return new GameDatabase(file.resolveSibling("profile-" + id + ".db"));
}
```

在 `Game` 类中，登录和退出账号共用 `switchProfile()` 方法完成身份切换。

```java
private void switchProfile(final String user, final GameDatabase target)
        throws SQLException {
    UserSettings preferences = new SettingsStore(target).load();
    if (!autoSave()) {
        throw new SQLException("Could not save progress before switch.");
    }
    startSession(user, target, preferences);
}
```

程序先读取目标身份的用户设置，再尝试自动保存当前身份的游戏进度。两项操作均成功后，调用 `startSession()` 创建新的校园及玩家对象。如果保存失败，则保留原来的身份和游戏进度。

登录后，玩家可以通过 `load` 读取该账号的手动存档，或使用 `continue` 恢复该账号上一次自动保存的进度。

**（7）实现自动存档、存档查询及继续游戏**

为避免玩家忘记手动存档，在主动退出游戏、输入流结束及切换身份时尝试自动保存游戏进度。

如果玩家只是启动游戏查看帮助信息，随后便退出，此时直接保存初始状态会覆盖上一次的游戏进度。因此，在 `Game` 类中使用 `checkpoint` 保存用于比较的游戏快照。

```java
boolean autoSave() {
    try {
        GameSnapshot current = createSnapshot();
        if (!current.hasSameProgress(checkpoint)) {
            new SnapshotStore(database, AUTO_SLOT).save(current);
            checkpoint = current;
            printLine("Progress auto-saved. Type 'continue' next time.");
        }
        return true;
    } catch (SQLException | IllegalArgumentException error) {
        printLine("Auto-save failed. Progress was not written.");
        return false;
    }
}
```

`hasSameProgress()` 方法比较玩家姓名、位置、负重上限、移动历史、背包物品、房间物品分布及储物柜状态。游戏进度发生变化时，程序写入自动存档，并更新 `checkpoint`。

前面的 `loadGame()` 方法对两种读档方式分别进行处理。使用 `continue` 恢复自动存档时，将该快照作为新的比较依据。使用 `load` 读取手动存档时，将 `checkpoint` 置空。即使读档后立即输入 `quit`，也会将刚读取的进度写入自动存档。

三种存档的使用方式如下。

| 存档类型 | 保存方式 | 数据库中的 `slot` | 读取方式 |
| --- | --- | --- | --- |
| 默认存档 | `save` | `default` | `load` |
| 自定义名称存档 | `save trip` | `trip` | `load trip` |
| 自动存档 | 由游戏自动保存 | `auto save` | `continue` |

自动存档的内部名称包含空格，而手动存档名只允许使用一个单词。因此，即使玩家输入 `save auto`，也不会覆盖自动存档。

玩家输入 `saves` 时，`SnapshotStore` 使用以下 SQL 语句按保存时间从新到旧查询存档。

```java
String sql = "SELECT slot, COALESCE(saved_at, 'unknown') AS stamp "
        + "FROM game_save ORDER BY saved_at DESC, slot";
```

`Game` 类将自动存档显示为 `[continue]`，其余存档直接显示对应的读档命令。保存时间统一使用 UTC，未记录保存时间的旧存档显示为 `unknown`。

**（8）兼容旧版本游戏存档**

随着校园物品、储物柜、本地账号及自动存档等功能的加入，数据库表结构及每局游戏包含的物品都发生了变化。为保留旧版本的游戏进度，程序分别记录数据库表结构版本和存档中的游戏内容版本。

| 版本标识 | 当前值 | 作用 |
| --- | :---: | --- |
| `PRAGMA user_version` | 4 | 判断数据库是否需要增加字段、数据表等 |
| `game_save.world_version` | 2 | 判断该份存档是否需要补充后来增加的校园物品 |

例如，1.0.0 版本的存档中没有粉笔、雨伞等后来增加的物品。若直接按照当前校园的物品清单进行检查，这些物品会被判定为缺失。

因此，在 `SnapshotStore` 类的 `readSnapshot()` 方法中，读取旧版游戏数据后，先对房间物品进行补充。

```java
List<String> history = readHistory(connection, rooms.keySet());
List<String> inventory = readItems(connection, rooms);
if (legacy) {
    CampusStock.upgrade(rooms);
}
return Optional.of(new GameSnapshot(name, location, (int) limit,
        history, inventory, rooms, unlocked));
```

当 `world_version` 为 1 时，`legacy` 为 `true`，程序调用 `CampusStock.upgrade()`，按照新增物品的初始位置和数量，将相应的物品标识补充至房间列表中，保留原有的玩家位置、背包内容及负重上限。

例如，玩家在旧版本中食用魔法饼干，携带钥匙进入讲堂并保存游戏。使用新版本读档后，玩家仍在讲堂，背包中保留钥匙，负重上限为 1000 克，讲堂中增加三支粉笔。此时拾取一支粉笔并重新存档，新的存档会记录当前游戏内容版本。再次读取时，讲堂中剩余两支粉笔，背包中保留一支，不会重复添加。

## 单元测试

### 1. 单元测试环境及配置

#### 1.1 测试框架的选择

随着游戏功能的不断扩充，工程中各个类之间的联系更加紧密。例如，玩家拾取物品时，需要同时考虑房间内的物品分布、玩家背包中的物品及负重上限。若仅通过手动运行游戏进行验证，难以全面检查各种边界条件及异常情况。

因此，本项目采用 JUnit 5 作为单元测试框架，结合 Maven 实现测试用例的统一管理及自动化执行。

在编写测试用例时，使用 JUnit 5 提供的注解及断言方法，设置测试所需的初始环境，并比较程序的实际执行结果与预期结果。项目中常用的注解及断言方法如下表所示。

| 注解或断言方法 | 作用 |
| --- | --- |
| `@Test` | 标识需要执行的测试方法。 |
| `@BeforeEach` | 在每个测试用例执行前完成初始化工作。 |
| `@AfterEach` | 在每个测试用例执行后完成资源释放等工作。 |
| `@TempDir` | 创建独立的临时目录，用于数据库及存档相关测试。 |
| `assertEquals()` | 判断实际值与预期值是否相等。 |
| `assertTrue()`、`assertFalse()` | 判断指定条件是否成立。 |
| `assertNull()`、`assertNotNull()` | 判断对象是否为空。 |
| `assertSame()` | 判断两个引用是否指向同一个对象。 |
| `assertThrows()` | 判断程序是否抛出预期类型的异常。 |

对于涉及数据库读写的测试，考虑到多个测试用例共用同一个数据库可能造成数据相互影响，因此在 `DatabaseTestSupport` 测试辅助类中，使用 `@BeforeEach` 和 `@TempDir` 为每个测试用例提供独立的数据库环境。

```java
@BeforeEach
final void prepareDatabase(@TempDir final Path directory) {
    Path file = directory.resolve("校园 #1").resolve("zuul.db");
    database = new GameDatabase(file);
}
```

每次执行测试用例前，JUnit 会创建一个独立的临时目录，并将其路径传入 `prepareDatabase()` 方法。测试结束后，由 JUnit 负责清理临时目录，避免测试过程中产生的数据影响其他测试用例及玩家实际使用的游戏存档。

同时，在数据库文件路径中加入中文、空格及特殊字符，可以进一步验证程序对不同文件路径的处理能力。

#### 1.2 Maven 测试配置

在前文项目构建与依赖管理的基础上，通过修改 `pom.xml` 文件，引入 JUnit 5 相关依赖及 Maven 测试执行插件，完成单元测试环境的配置。

##### （1）引入 JUnit 5 依赖

在 `pom.xml` 文件的 `<dependencies>` 节点中添加以下配置。

```xml
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>5.14.5</version>
    <scope>test</scope>
</dependency>
```

其中，`junit-jupiter` 提供编写及运行 JUnit 5 测试用例所需的相关组件。将依赖范围设置为 `test`，使其仅在测试代码的编译及执行过程中使用，避免将测试相关依赖打包至最终生成的游戏程序中。

##### （2）配置测试代码目录

由于本项目保留了样例工程原有的目录结构，因此在 `pom.xml` 文件的 `<build>` 节点中指定源代码及测试代码所在的目录。

```xml
<sourceDirectory>src</sourceDirectory>
<testSourceDirectory>test</testSourceDirectory>
```

项目源代码存放在 `src` 目录下，单元测试代码存放在 `test` 目录下。两个目录采用相同的包结构，便于查找被测类及其对应的测试类，同时方便对具有包级访问权限的类及方法进行测试。

##### （3）配置 Maven Surefire 插件

在 `<plugins>` 节点中添加 Maven Surefire 插件。

```xml
<plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-surefire-plugin</artifactId>
    <version>3.5.4</version>
</plugin>
```

Maven Surefire 插件用于在 Maven 构建生命周期的 `test` 阶段执行单元测试。

本项目中的测试类统一采用以 `Test` 结尾的命名方式，如 `PlayerTest`、`RoomItemsTest` 和 `GameSnapshotTest` 等。执行测试时，Surefire 插件会自动识别符合命名规则的测试类，运行其中的测试用例，并生成相应的测试报告。

#### 1.3 测试的执行方式

完成上述配置后，可以通过项目中提供的 Maven Wrapper 执行单元测试。

在 Windows 环境下，打开 PowerShell，进入项目根目录，执行以下命令。

```powershell
.\mvnw.cmd test
```

在 macOS 或 Linux 环境下，执行以下命令。

```bash
./mvnw test
```

Maven 会依次完成项目源代码编译、测试代码编译及单元测试的执行，并在控制台输出各个测试类的执行结果。

在开发过程中，若只需要验证某一项功能，也可以通过 `-Dtest` 参数指定需要执行的测试类。例如，修改玩家背包管理功能后，可以单独执行 `PlayerTest` 中的测试用例。

```powershell
.\mvnw.cmd "-Dtest=PlayerTest" test
```

若需要进一步定位某个具体功能的问题，还可以指定单个测试方法。例如，验证玩家拾取物品超出负重上限时，背包及房间中的物品是否保持不变。

```powershell
.\mvnw.cmd "-Dtest=PlayerTest#testOverweightKeepsBothLists" test
```

测试完成后，Maven Surefire 插件会在 `target/surefire-reports` 目录下生成 TXT 和 XML 格式的测试报告，记录各个测试类的用例数量、执行时间、失败数量、错误数量及跳过数量等信息，便于后续查看测试结果及分析测试失败的原因。

### 2. 单元测试概览

在完成样例工程重构时，已经针对命令解析、命令分派及房间移动等功能编写了 4 个测试类，共 15 个单元测试用例。在此基础上，随着游戏功能的逐步扩充，对原有测试类进行完善，并针对新增功能编写相应的测试类。

目前，项目在 `test/cn/edu/whut/sept/zuul` 目录下共包含 17 个测试类、1 个测试辅助类，共计 152 个单元测试用例。

根据各个测试类的主要测试对象及功能，将其划分为命令解析与处理、房间物品管理与校园探索、玩家管理与随机传送、游戏流程与胜利条件、游戏存档及用户设置、用户账号及自动存档六个部分。

各个测试类的主要测试内容及用例数量如下表所示。

| 测试类 | 测试对象 | 主要测试内容 | 用例数量 |
| --- | --- | --- | ---: |
| `CommandWordsTest` | `CommandWords` | 命令注册与查询、未知命令处理及命令列表展示顺序 | 3 |
| `ParserTest` | `Parser`、`Command` | 命令词及参数解析、空白输入、多余参数及中文输入处理 | 7 |
| `CommandHandlerTest` | 各命令处理器 | 移动、回退、物品管理、帮助、任务提交及退出等命令的执行结果与参数校验 | 28 |
| `RoomItemsTest` | `Room`、`Item` | 物品属性、房间物品管理、同名物品处理及物品重量统计 | 7 |
| `LookHandlerTest` | `LookHandler` | 房间信息展示、物品列表显示、空房间及错误参数处理 | 3 |
| `ExplorationTest` | 校园探索相关功能 | 批量拾取与丢弃、校园地图、储物柜、魔法饼干线索及物品状态恢复 | 8 |
| `PlayerTest` | `Player` | 玩家初始化、连续回退、背包管理、负重限制及魔法饼干的食用效果 | 18 |
| `TeleportRoomTest` | `TeleportRoom` | 随机传送目的地的选择、候选房间配置及无效参数处理 | 5 |
| `GameTest` | `Game` | 房间移动、随机传送、魔法饼干生成、输入结束、读档及游戏结束流程 | 15 |
| `WinConditionTest` | `WinCondition` | 任务提交地点、任务物品、背包状态及胜利条件判定 | 6 |
| `GameDatabaseTest` | `GameDatabase` | 数据库初始化、重复连接、外键约束及数据库版本兼容性 | 5 |
| `GameSnapshotTest` | `GameSnapshot` | 游戏快照的创建与恢复、数据独立性及无效快照校验 | 6 |
| `SnapshotStoreTest` | `SnapshotStore` | 存档保存与读取、多存档隔离、事务回滚及数据完整性校验 | 6 |
| `SettingsStoreTest` | `SettingsStore` | 用户设置的保存、读取、独立更新及无效设置处理 | 3 |
| `PersistenceCommandTest` | 存档及用户设置相关命令 | 存读档、中文存档名、用户设置持久化及数据库操作失败时的状态保护 | 13 |
| `AccountTest` | 用户账号相关功能 | 账号注册、登录、重名校验、账号切换及不同用户之间的数据隔离 | 9 |
| `AutoSaveTest` | 自动存档相关功能 | 自动保存、继续游戏、存档时间、账号切换及自动存档失败处理 | 10 |
| **合计** | | | **152** |

除了上述测试类外，项目中还编写了 `DatabaseTestSupport` 测试辅助类，用于提取数据库相关测试中的公共操作，包括临时数据库的创建、游戏快照的比较及测试数据的准备等，减少不同测试类之间的重复代码。该类本身不包含独立的测试用例，因此未计入上述测试类数量。

在测试用例的设计过程中，主要从以下几个方面进行考虑。

- **正常情况测试**　验证各项功能在正确输入及满足执行条件时能否得到预期结果。例如，玩家成功拾取物品后，房间内的相应物品减少，背包中的物品及负重随之增加。
- **边界值测试**　针对具有数值限制或临界条件的功能，选取边界值及其附近的数据进行测试。例如，玩家背包的初始负重上限为 700 克，分别验证拾取物品后总重量恰好达到 700 克及超过上限 1 克时的执行结果。
- **异常情况测试**　验证程序对非法输入及异常操作的处理能力。例如，输入不存在的移动方向、拾取不存在的物品、读取无效存档及使用重复的账号名称进行注册等。
- **状态一致性测试**　验证不同操作执行前后游戏状态的正确性。例如，玩家通过随机传送房间后执行 `back` 命令，应返回进入传送房间前所在的房间，同时保持背包中的物品及负重上限不变。

### 3. 单元测试用例设计

由于项目中的测试用例较多，下面按照被测功能进行分类，选取具有代表性的测试用例，介绍其设计依据及具体实现过程。

#### 3.1 命令解析与处理

**测试目的**

验证游戏中的命令能否被正确识别、解析并分派至对应的命令处理器，同时检查玩家输入未知命令、缺少参数或携带多余参数时，程序能否正确处理。

该部分主要涉及 `CommandWordsTest`、`ParserTest` 和 `CommandHandlerTest` 三个测试类，共 38 个测试用例。

| 测试方法 | 选择原因 | 用例说明 |
| --- | --- | --- |
| `testRegisteredCommandHandlers()` | 验证命令注册功能 | 检查所有已注册的命令能否找到对应的命令处理器，并验证处理器类型是否正确。 |
| `testUnknownCommand()` | 异常输入测试 | 输入未注册的命令及空值，检查命令注册表的查询结果。 |
| `testExtraWordsOnOneLine()` | 参数解析测试 | 检查解析器能否识别多余参数，并保证当前命令不会影响下一行命令的解析。 |
| `testChineseArgumentsInBothEncodings()` | 字符编码测试 | 分别使用 GBK 和 UTF-8 编码构造输入流，检查中文玩家姓名及存档名称能否正确解析。 |
| `testGoWithExtraWords()` | 异常参数测试 | 输入 `go east now`，检查程序是否拒绝执行移动操作，并保持玩家位置及移动历史不变。 |
| `testEatWithExtraWords()` | 状态一致性测试 | 输入 `eat cookie later`，检查魔法饼干是否仍在背包中，玩家负重及负重上限是否保持不变。 |
| `testBackWithArgumentKeepsHistory()` | 异常操作后的状态检查 | 输入带有多余参数的 `back` 命令，检查移动历史是否被错误消耗。 |

以 `CommandHandlerTest` 中的 `testBackWithArgumentKeepsHistory()` 方法为例，其实现代码如下。

```java
@Test
void testBackWithArgumentKeepsHistory() {
    Room lab = new Room("in a lab");
    room.setExit("east", lab);
    Assertions.assertSame(lab, testPlayer.tryMove("east"));

    assertReply("back", "east", "Type 'back' without an argument.");
    Assertions.assertSame(lab, testPlayer.getCurrentRoom());
    assertReply("back", null, room.getLongDescription());
    Assertions.assertSame(room, testPlayer.getCurrentRoom());
}
```

首先创建实验室房间，并将其设置为当前房间的东侧出口，使玩家向东移动至实验室。

随后模拟玩家输入错误命令 `back east`，检查程序能否给出正确的使用提示，并通过 `assertSame()` 判断玩家是否仍然位于实验室。

最后再次执行正确的 `back` 命令，检查玩家能否返回原来的房间。通过连续执行错误命令和正确命令，可以进一步判断错误操作是否破坏了玩家已有的移动历史。

#### 3.2 房间物品管理与校园探索

**测试目的**

验证房间对物品的存储、查询及重量统计功能，检查 `look` 命令能否正确展示房间信息。同时，对批量物品管理、校园地图及储物柜等扩展功能进行测试。

该部分主要涉及 `RoomItemsTest`、`LookHandlerTest` 和 `ExplorationTest` 三个测试类，共 18 个测试用例。

| 测试方法 | 选择原因 | 用例说明 |
| --- | --- | --- |
| `testIndependentRooms()` | 数据独立性测试 | 向一个房间添加物品，检查其他房间的物品列表是否受到影响。 |
| `testItemsWithSameName()` | 同名物品测试 | 向房间中添加名称相同但描述及重量不同的物品，检查两件物品能否同时保存。 |
| `testLookWithItems()` | 正常功能测试 | 检查 `look` 命令能否正确输出房间描述、出口、物品名称、重量及详细描述。 |
| `testLookInEmptyRoom()` | 空值情况测试 | 在没有物品的房间中执行 `look` 命令，检查程序能否给出相应提示。 |
| `testSplitStack()` | 批量操作测试 | 分批拾取及丢弃同名物品，检查房间与背包中的物品数量及重量统计。 |
| `testAtomicTransfer()` | 批量操作的边界测试 | 当背包仅能容纳部分物品时，检查程序是否拒绝整次批量拾取操作。 |
| `testMap()` | 地图功能测试 | 检查拾取地图、移动、回退及丢弃地图后，地图命令的执行结果。 |
| `testLocked()` | 操作条件测试 | 分别在错误地点、未携带钥匙及参数错误的情况下尝试打开储物柜。 |
| `testLiveClue()` | 游戏状态关联测试 | 检查魔法饼干的位置发生变化或被食用后，储物柜中的线索是否同步更新。 |

以储物柜中的魔法饼干线索测试为例，游戏中的魔法饼干可以被玩家拾取、丢弃及食用，因此储物柜中提供的线索也应随着魔法饼干的实际状态发生变化。

在 `testLiveClue()` 方法中，通过模拟玩家连续执行游戏命令，分别验证以下四种情况。

| 操作阶段 | 魔法饼干的实际状态 | 预期线索 |
| --- | --- | --- |
| 首次打开储物柜 | 位于计算机实验室 | `The cookie is in a computing lab` |
| 拾取魔法饼干后 | 位于玩家背包中 | `The cookie is in your backpack` |
| 在校园酒吧中丢弃魔法饼干后 | 位于校园酒吧 | `The cookie is in the campus pub` |
| 食用魔法饼干后 | 魔法饼干已被消耗 | `The cookie has been eaten` |

通过上述测试，可以检查储物柜提供的线索是否与当前游戏中的物品状态保持一致，避免玩家根据已经失效的线索寻找魔法饼干。

#### 3.3 玩家管理与随机传送

**测试目的**

验证 `Player` 类对玩家位置、移动历史、背包物品及负重的管理功能，同时检查魔法饼干的食用效果及随机传送房间的传送机制。

该部分主要涉及 `PlayerTest` 和 `TeleportRoomTest` 两个测试类，共 23 个测试用例。

| 测试方法 | 选择原因 | 用例说明 |
| --- | --- | --- |
| `testInitialState()` | 初始状态测试 | 检查玩家创建后的初始位置、背包状态及负重上限。 |
| `testBackThroughRepeatedRoom()` | 连续回退测试 | 使玩家多次经过同一个房间，检查能否按照实际移动顺序逐次回退。 |
| `testFailedMoveKeepsHistory()` | 异常移动测试 | 检查移动失败时是否错误地增加移动历史记录。 |
| `testExactLimitAndWeightlessItem()` | 边界值测试 | 检查背包重量恰好达到负重上限时，能否继续拾取重量为 0 的物品。 |
| `testOverweightKeepsBothLists()` | 边界值测试 | 检查拾取物品后总重量超过上限 1 克时，房间及背包中的物品是否保持不变。 |
| `testEatingIncreasesCapacity()` | 魔法饼干功能测试 | 检查食用魔法饼干后负重上限是否增加，以及原本无法拾取的物品能否正常拾取。 |
| `testTeleportSkipsPortalInHistory()` | 传送与回退关联测试 | 检查玩家传送后执行 `back` 命令能否返回进入传送房间前所在的房间。 |
| `testOneDrawPerEntry()` | 随机传送机制测试 | 检查查询出口时是否触发传送，以及每次进入传送房间时是否只选择一次目的地。 |
| `testDistinctDestinationsAreCopied()` | 候选房间配置测试 | 检查重复的候选房间及外部集合的修改是否影响传送目的地的选择。 |

##### （1）玩家背包负重测试

玩家背包的初始负重上限为 700 克。在设计测试用例时，分别选取恰好达到负重上限及超过负重上限 1 克的情况进行边界值测试。

以 `testOverweightKeepsBothLists()` 方法为例。

```java
@Test
void testOverweightKeepsBothLists() {
    final Item bag = new Item("bag", "A bag.", 650);
    final Item box = new Item("box", "A small box.", 51);
    final Item key = new Item("key", "A key.", 10);
    room.addItem(bag);
    room.addItem(box);
    room.addItem(key);
    player.takeItem("bag");

    Assertions.assertEquals(Player.TakeResult.TOO_HEAVY,
            player.takeItem("box"));
    Assertions.assertEquals(List.of(bag), player.getItems());
    Assertions.assertEquals(List.of(box, key), room.getItems());
    Assertions.assertEquals(bag.getWeightInGrams(),
            player.getCarriedWeightInGrams());
    Assertions.assertEquals(
            box.getWeightInGrams() + key.getWeightInGrams(),
            room.getTotalItemWeightInGrams());
}
```

首先在房间中放置重量分别为 650 克、51 克和 10 克的三个物品。玩家拾取第一个物品后，背包的剩余容量为 50 克。

此时尝试拾取重量为 51 克的物品，总重量将达到 701 克，超过玩家的负重上限 1 克，因此预期返回 `TOO_HEAVY`。

随后通过断言检查背包及房间中的物品列表、物品顺序及重量统计，验证拾取失败后各项数据均保持不变。

##### （2）随机传送测试

由于随机传送房间的目的地具有不确定性，若直接使用随机生成的结果进行测试，则同一测试用例在多次执行时可能产生不同的结果，也难以保证每个候选房间均得到测试。

因此，在 `TeleportRoomTest` 类中通过重写 `Random` 类的 `nextInt()` 方法，控制每次返回的随机数。

```java
@Override
public int nextInt(final int bound) {
    int index = bounds.size() % bound;
    bounds.add(bound);
    return index;
}
```

其中，`bounds` 用于记录每次调用随机数生成器时传入的候选房间数量。通过对调用次数和候选房间数量进行取模运算，可以依次返回不同的候选房间索引。

例如，当存在两个候选房间时，依次返回索引 0 和 1，从而可以准确判断玩家每次进入传送房间后应当到达的位置，并检查随机数生成器的调用次数是否符合预期。

#### 3.4 游戏流程与胜利条件

**测试目的**

验证游戏初始化、房间移动、任务物品收集及任务提交等功能，检查玩家在不同游戏状态下能否正确触发胜利条件，同时验证游戏的正常退出及输入结束处理。

该部分主要涉及 `GameTest` 和 `WinConditionTest` 两个测试类，共 21 个测试用例。

| 测试方法 | 选择原因 | 用例说明 |
| --- | --- | --- |
| `testCookiePlacement()` | 随机物品生成测试 | 依次指定魔法饼干的候选房间，检查每局游戏是否只生成一块魔法饼干。 |
| `testCookieDoesNotRespawn()` | 物品状态测试 | 检查玩家食用魔法饼干后，重新进入房间时是否重复生成魔法饼干。 |
| `testOfficeIdentity()` | 任务地点判定测试 | 创建与办公室描述相同的其他房间，检查程序是否能够正确区分任务提交地点。 |
| `testItemIdentity()` | 任务物品判定测试 | 使用与任务物品名称相同的普通物品，检查其是否能够替代真正的任务物品。 |
| `testDropAndRetake()` | 胜利条件变化测试 | 检查任务物品丢弃及重新拾取后，胜利条件的判断结果是否正确。 |
| `testSubmitWithoutEatingCookie()` | 游戏规则测试 | 玩家未食用魔法饼干时尝试收集全部任务物品并提交任务，检查负重限制及任务失败提示。 |
| `testRetrySubmissionAfterTeleport()` | 多次任务提交测试 | 检查玩家传送至其他房间、丢弃任务物品及重新拾取后多次提交任务的执行结果。 |
| `testWinAfterLoadingTeleport()` | 读档后的游戏流程测试 | 检查玩家传送后保存进度，重新启动游戏并读档后能否正确回退及完成任务。 |
| `testQuitWhenReady()` | 游戏结束条件测试 | 玩家满足胜利条件时主动退出，检查程序是否错误地判定为游戏胜利。 |

游戏的胜利条件由任务提交地点及玩家背包中的任务物品共同决定。为了验证两者之间的关系，在 `WinConditionTest` 中分别对不同条件组合进行测试。

| 玩家位置 | 是否携带教材 | 是否携带实验报告 | 预期判定结果 |
| --- | :---: | :---: | --- |
| 非计算机管理办公室 | 是 | 是 | `WRONG_ROOM` |
| 计算机管理办公室 | 否 | 否 | `MISSING_BOTH` |
| 计算机管理办公室 | 是 | 否 | `MISSING_REPORT` |
| 计算机管理办公室 | 否 | 是 | `MISSING_BOOK` |
| 计算机管理办公室 | 是 | 是 | `READY` |

此外，在 `GameTest` 中通过模拟玩家输入命令，对满足胜利条件后执行 `submit` 和 `quit` 两种不同操作进行测试。

当玩家满足所有任务条件并执行 `submit` 命令时，游戏应输出胜利信息并结束运行。若玩家选择执行 `quit` 命令，则应按照正常退出流程结束游戏，避免在尚未提交任务的情况下提前判定玩家获胜。

#### 3.5 游戏存档及用户设置

**测试目的**

验证 SQLite 数据库的初始化、游戏快照的创建与恢复、游戏存档的保存与读取以及用户设置的持久化功能，同时检查数据库操作发生异常时对已有数据的保护能力。

该部分主要涉及 `GameDatabaseTest`、`GameSnapshotTest`、`SnapshotStoreTest`、`SettingsStoreTest` 和 `PersistenceCommandTest` 五个测试类，共 33 个测试用例。

| 测试方法 | 选择原因 | 用例说明 |
| --- | --- | --- |
| `testCreateAndReopen()` | 数据库初始化测试 | 检查首次访问数据库时能否正确创建数据表，以及重新连接后能否读取已有数据。 |
| `testForeignKeyOnNewConnection()` | 数据完整性测试 | 尝试向数据库插入不存在对应存档的房间记录，检查外键约束是否生效。 |
| `testUnsupportedSchemaVersion()` | 版本兼容性测试 | 将数据库结构版本修改为不支持的版本，检查程序是否拒绝打开该数据库。 |
| `testRestoreOnAnotherCampus()` | 游戏快照恢复测试 | 在新创建的校园环境中恢复已有游戏快照，检查房间及物品对象是否正确对应。 |
| `testImpossibleRoutes()` | 异常快照测试 | 构造不符合校园地图连接关系的移动历史，检查程序是否拒绝恢复。 |
| `testRoundTrip()` | 存档读写测试 | 保存游戏快照并重新读取，比较保存前后的玩家状态、移动历史及物品分布。 |
| `testReplaceOnlyOneSlot()` | 多存档隔离测试 | 覆盖指定存档，检查其他存档及用户设置是否受到影响。 |
| `testRollbackAndRetry()` | 数据库事务测试 | 模拟存档写入过程中发生异常，检查事务能否正确回滚，并验证后续能否重新保存。 |
| `testIndependentUpdates()` | 用户设置独立性测试 | 分别修改玩家姓名及自动查看物品设置，检查两项设置是否相互影响。 |
| `testInvalidStoredValues()` | 异常数据测试 | 向数据库写入无效设置，检查程序能否采用默认值并保留其他有效设置。 |
| `testChineseSlotsAfterRestart()` | 中文存档测试 | 使用不同的中文存档名称保存游戏，重新启动游戏后分别读取并核对游戏状态。 |
| `testSettingsSurviveNewGameAndOldSave()` | 存档与设置关联测试 | 检查读取旧存档后，当前玩家姓名、新游戏默认姓名及自动查看物品设置是否符合预期。 |

以 `SnapshotStoreTest` 中的 `testRollbackAndRetry()` 方法为例，游戏存档的保存涉及多张数据表。若保存过程中某一条 SQL 语句执行失败，可能出现部分数据已经更新，而其他数据仍然保留原有内容的情况。

为了验证事务回滚机制，在测试数据库中创建临时触发器，使程序在写入移动历史记录的过程中发生异常。核心测试代码如下。

```java
executeSql("CREATE TRIGGER stop_history BEFORE INSERT "
        + "ON room_history WHEN NEW.position = 5 "
        + "BEGIN SELECT RAISE(ABORT, 'interrupted'); END");
Assertions.assertThrows(SQLException.class, () -> store.save(next));
assertSnapshotEquals(previous, store.load().orElseThrow());

executeSql("DROP TRIGGER stop_history");
store.save(next);
assertSnapshotEquals(next, store.load().orElseThrow());
```

其中，`previous` 表示原有存档中的游戏快照，`next` 表示玩家继续游戏后创建的新快照。

在触发器生效的情况下，使用 `assertThrows()` 检查保存过程中是否抛出 `SQLException` 异常。随后重新读取存档，并通过 `assertSnapshotEquals()` 方法检查其内容是否与原有快照一致，从而验证事务回滚是否生效。

最后删除触发器，再次执行保存操作，并比较重新读取的快照与新快照是否一致，验证数据库操作失败后仍然能够正常保存游戏进度。

#### 3.6 用户账号及自动存档

**测试目的**

验证用户账号的注册、登录及退出功能，检查不同账号之间的游戏存档及用户设置是否相互独立。同时，对自动存档的触发条件、继续游戏及自动存档失败时的处理进行测试。

该部分主要涉及 `AccountTest` 和 `AutoSaveTest` 两个测试类，共 19 个测试用例。

| 测试方法 | 选择原因 | 用例说明 |
| --- | --- | --- |
| `testDuplicateRegistration()` | 重复注册测试 | 使用相同的账号名称及不同的密码重复注册，检查原有账号是否受到影响。 |
| `testFailedLogin()` | 登录失败测试 | 登录不存在的账号，检查当前玩家位置及移动历史是否保持不变。 |
| `testGuestAndAccount()` | 游客与账号隔离测试 | 游客及已注册用户分别使用相同的存档名称保存游戏，检查各自的存档及设置能否独立读取。 |
| `testTwoProfiles()` | 多账号隔离测试 | 使用两个不同的账号保存游戏，检查玩家位置、背包物品及用户设置是否相互独立。 |
| `testIdleSession()` | 自动存档触发条件测试 | 在游戏进度未发生变化的情况下退出，检查是否产生不必要的自动存档。 |
| `testQuitAndContinue()` | 自动存档与续玩测试 | 执行 `quit` 命令退出游戏，重新启动后通过 `continue` 命令恢复游戏进度。 |
| `testEndOfInput()` | 输入结束测试 | 模拟输入流结束，检查程序能否自动保存最后一次操作产生的游戏进度。 |
| `testManualSlots()` | 存档隔离测试 | 检查默认存档、自定义名称为 `auto` 的存档及自动存档能否相互独立。 |
| `testSwitchAndResume()` | 账号切换测试 | 在游客及已注册账号之间切换，检查能否分别恢复各自的自动存档。 |
| `testWriteFailure()` | 自动存档异常测试 | 模拟数据库写入失败，检查程序是否保留当前游戏状态及原有自动存档。 |
| `testVictoryKeepsCheckpoint()` | 游戏结束后的存档测试 | 检查玩家取得游戏胜利后，是否保留原有自动存档。 |

以自动存档及继续游戏功能为例，`AutoSaveTest` 中的 `testQuitAndContinue()` 方法实现如下。

```java
@Test
void testQuitAndContinue() {
    String saved = session("take key", "go west", "open locker",
            "drop key", "take dice 2", "quit");
    Assertions.assertTrue(saved.contains("Progress auto-saved."));
    String next = session("continue", "open locker", "items", "back");
    Assertions.assertTrue(next.contains("compass reads"));
    Assertions.assertTrue(next.contains("Backpack total: 16 g"));
    Assertions.assertTrue(next.lastIndexOf("main entrance")
            > next.indexOf("compass reads"));
}
```

其中，`session()` 方法由测试辅助类 `DatabaseTestSupport` 提供，用于模拟一次游戏的启动及玩家输入，并返回游戏运行过程中产生的输出信息。

第一次调用 `session()` 方法时，模拟玩家拾取钥匙、进入校园酒吧、打开储物柜、丢弃钥匙、拾取两枚骰子并退出游戏的过程，随后检查程序是否成功执行自动存档。

第二次调用 `session()` 方法时，重新创建游戏实例，并通过 `continue` 命令恢复上一次的游戏进度。此时主要检查以下三个方面。

- **房间状态**　玩家未携带钥匙时仍然可以查看储物柜中的线索，说明储物柜的开启状态得到了恢复。
- **背包状态**　执行 `items` 命令后，背包总重量为 16 克，与退出游戏前两枚骰子的总重量一致。
- **移动历史**　执行 `back` 命令后，玩家能够从校园酒吧返回学校正门，说明原有移动历史得到了恢复。

通过模拟前后两次游戏运行过程，可以验证自动存档及继续游戏功能对玩家位置、背包物品、房间状态及移动历史的恢复情况。

### 4. 单元测试结果

在 JDK 17 环境下，通过 Maven 执行全部单元测试，17 个测试类中的 152 个测试用例全部通过，失败、错误及跳过的用例数均为 0，测试通过率为 100%。

测试结果如下图所示。

![Maven 单元测试结果，152 个用例全部通过](img/test/unit-test-results-1.3.0.png)

## 系统测试

### 1. 系统测试环境及方法

在 Windows 11、JDK 17 环境下，采用黑盒测试方法，运行 `world-of-zuul.jar`，按玩家的操作顺序输入命令，记录控制台输出和退出码。每组用例使用独立的工作目录，组内重启游戏时保留原有存档。各项操作均符合预期时，该组用例才记为通过。

### 2. 系统测试用例设计

用例编号与 `test/SYSTEM_TEST.md` 一致。下表记录 1.3.0 版本的实测结果，涉及魔法饼干和随机传送的地点以本次运行为例。

#### 2.1 游戏启动、输入与退出

| 编号 | 主要操作 | 预期结果 | 实际结果 |
| --- | --- | --- | --- |
| SYS-01 | 首次启动，依次执行 `help`、`settings`、`quit` | 显示全部命令和默认设置，正常退出 | 列出 22 个命令，姓名为 Player，自动查看关闭，退出码为 0 |
| SYS-02 | 输入空行、`east`、`go`、`go north`，再进入讲堂并回退两次 | 无效输入不改变位置及移动历史 | 第一次回到正门，第二次提示无历史记录 |
| SYS-03 | 分别在启动后、空行后、保存进度后结束输入 | 正常退出，最后一条存档命令生效 | 三次退出码均为 0，重启读档后钥匙仍在背包中 |

#### 2.2 校园探索与物品管理

| 编号 | 主要操作 | 预期结果 | 实际结果 |
| --- | --- | --- | --- |
| SYS-04 | 经实验室进入办公室，向北移动失败后连续执行两次 `back` | 移动失败不增加回退记录 | 依次返回实验室和正门 |
| SYS-05 | 拿起地图和钥匙，放下钥匙，再执行 `drop all` | 物品转移前后总重量不变 | 背包重量依次为 55、20、0 克，与房间物品合计始终为 235 克 |
| SYS-06 | 携带饼干和教材，再尝试拾取地图 | 达到负重上限后拒绝超重物品 | 背包保持 700 克，地图仍在正门 |
| SYS-07 | 连续执行两次 `eat cookie`，再拾取教材和实验报告 | 同一块饼干只能提高一次负重上限 | 上限升至 1000 克，两件任务物品共重 730 克 |
| SYS-08 | 携带钥匙进入传送房间，再连续回退两次 | 落点在候选房间内，物品保留，回退时跳过传送入口 | 本次传送至酒吧，钥匙仍在，依次退回办公室和实验室 |
| SYS-09 | 分别给 `go`、`take`、`drop`、`eat`、`save`、`back` 和 `quit` 添加多余参数 | 拒绝错误操作，允许继续游戏 | 7 条错误命令均被拒绝，位置、物品、存档及移动历史未改变 |

#### 2.3 游戏胜利条件

| 编号 | 主要操作 | 预期结果 | 实际结果 |
| --- | --- | --- | --- |
| SYS-10 | 在正门提交任务，再到办公室分别空手提交、仅携带报告提交 | 区分地点错误和物品缺失 | 依次提示地点错误、缺少两件物品、缺少教材，游戏继续 |
| SYS-11 | 食用饼干，集齐教材和报告，在实验室执行 `save trip` 后退出。重启后读档，向东进入办公室并执行 `submit` | 恢复进度并完成任务 | 读档后背包重 730 克，上限为 1000 克。提交后显示 `You win!`，游戏结束 |

<details>
<summary>查看 SYS-11 读档通关的控制台输出</summary>

```text
> Game loaded from slot 'trip'.
You are in a computing lab.
Exits: east north
Fans hum. Someone taped 'OFFICE' to the east door.
> Room items:
- usb x2 (10 g each, 20 g total)
- keyboard (720 g)
Room total: 740 g
Backpack items:
- book (650 g)
- report (80 g)
Backpack total: 730 g (limit: 1000 g)
> You are in the computing admin office.
Exits: east west
The clerk inks a stamp. The east door glows blue.
> The clerk stamps your report just as the bell rings.
You submit the book and the report. You win!
```

</details>

#### 2.4 游戏存档及用户设置

| 编号 | 主要操作 | 预期结果 | 实际结果 |
| --- | --- | --- | --- |
| SYS-12 | 在正门保存默认档，先后在讲堂和酒吧保存 `day1` | 同名保存只覆盖指定存档 | `load` 回到正门，`load day1` 回到酒吧 |
| SYS-13 | 带钥匙进入实验室，执行 `load missing` | 读档失败时保留当前进度 | 仍在实验室，钥匙未丢失，可以回退到正门 |
| SYS-14 | 以 Lin 存档，改名为 Bo 并开启自动查看，重启后读取旧档 | 读档恢复当前姓名，保留新游戏设置 | 当前姓名为 Lin，默认姓名为 Bo，自动查看仍开启 |
| SYS-15 | 设置姓名为小林，在正门和酒吧分别保存“春天”和“秋天”，重启后读取 | 中文姓名显示正确，两份存档互不覆盖 | 姓名仍为小林，依次回到正门和酒吧 |
| SYS-16 | 以不换行空格为姓名，给存档名 A 追加不换行空格或零宽空格后尝试存读档 | 拒绝无效名称，保留原有数据 | 姓名仍为 Lin，原存档 A 仍能恢复正门进度 |

#### 2.5 校园地图、储物柜及批量物品管理

| 编号 | 主要操作 | 预期结果 | 实际结果 |
| --- | --- | --- | --- |
| SYS-17 | 拾取地图，进入讲堂后回退，再丢下地图 | 仅携带地图时可查看当前位置 | 地图依次标出讲堂和正门，丢下后无法使用 |
| SYS-18 | 空手尝试开柜，再用钥匙开柜，放下钥匙并存档。重启后读档查看线索 | 保留开柜状态，线索指向饼干所在房间 | 首次提示需要钥匙，读档后可直接查看，按线索在讲堂找到饼干 |
| SYS-19 | 拿起 3 支粉笔，放下 2 支，尝试错误数量后存档并重启读取 | 错误操作不改变数量，读档后分布不变 | 讲堂剩 2 支共 10 克，背包中有 1 支重 5 克 |
| SYS-20 | 在 1.0.0 中食用饼干，带钥匙到讲堂存档。用 1.3.0 读档，拿走 1 支粉笔，重存后再读 | 保留旧进度，新增物品只补充一次 | 钥匙及 1000 克负重上限保留，讲堂粉笔由 3 支减至 2 支 |

#### 2.6 本地账号管理

| 编号 | 主要操作 | 预期结果 | 实际结果 |
| --- | --- | --- | --- |
| SYS-21 | 更换口令重复注册“小林”，分别尝试新旧口令 | 重复注册不覆盖已有账号 | 重复注册失败，仅原口令能登录 |
| SYS-22 | 游客和账号 A 分别在正门、讲堂保存 `day`，切换身份后读档 | 同名存档及用户设置相互独立 | 游客回到正门，A 回到讲堂，各自姓名不变 |
| SYS-23 | A 带钥匙到实验室，开启自动查看并保存。切换到 B，在酒吧保存，再分别读档 | 两个账号的背包、位置及设置独立 | B 首次登录时背包为空、自动查看关闭。读档后 A 在实验室并持有钥匙，B 在酒吧 |
| SYS-24 | 输入非法账号和多余参数，尝试登录不存在的账号，最后在口令提示处结束输入 | 失败操作不影响移动历史，输入结束时正常退出 | 玩家仍可从讲堂回退到正门，程序正常退出 |

#### 2.7 自动存档及继续游戏

| 编号 | 主要操作 | 预期结果 | 实际结果 |
| --- | --- | --- | --- |
| SYS-25 | 在正门保存默认档，在酒吧手动保存 `auto`，到实验室退出。重启后查看 `saves` 并分别读档 | 三种存档独立，列表显示保存时间 | `continue`、`load auto`、`load` 依次恢复实验室、酒吧和正门，时间以 UTC 显示 |
| SYS-26 | 在讲堂拿 2 支粉笔后结束输入。重启仅查看存档列表并退出，再次启动后续玩 | 只读操作不覆盖已有进度 | 仍在讲堂，背包中粉笔共 10 克，可回退到正门 |
| SYS-27 | 游客在酒吧登录 A，A 到讲堂拾取教材后退出账号，再分别续玩 | 按身份恢复自动存档 | 游客回到酒吧，A 回到讲堂并持有 650 克的教材 |
| SYS-28 | 开柜后放下钥匙并退出，重启后先输入 `continue now`，再输入 `continue` | 拒绝多余参数，正确续玩后保留开柜状态 | 首次仅提示用法，续玩后钥匙留在酒吧，仍可查看柜内线索 |
| SYS-29 | 在酒吧退出游戏，另开一局直接通关，再重启执行 `continue` | 通关不覆盖上一局的自动存档 | 新一局提交任务获胜，重启后仍可回到酒吧 |

<details>
<summary>查看 SYS-25 三种存档的控制台输出</summary>

```text
> Saved games (UTC):
- [continue] | 2026-12-26T14:37:34.035Z
- load auto | 2026-12-26T14:37:34.028Z
- load default | 2026-12-26T14:37:34.020Z
> Resumed your auto-save.
You are in a computing lab.
Exits: east north
Fans hum. Someone taped 'OFFICE' to the east door.
> Game loaded from slot 'auto'.
You are in the campus pub.
Exits: east
A dart points to a brass locker. Try 'open locker'.
> Game loaded from slot 'default'.
You are outside the main entrance of the university.
Exits: east south west
Rain taps the gate. A bell rings in the theater to the east.
```

</details>

### 3. 系统测试中发现的问题及修复

首次对 0.8.0 版本进行系统测试时，16 组用例中有 12 组通过，4 组未通过。针对这 4 组用例定位并修复了以下问题。

| 缺陷及用例 | 问题及原因 | 修复方法 | 复测结果 |
| --- | --- | --- | --- |
| BUG-001（SYS-15） | Windows 代码页 936 与程序固定使用的 UTF-8 不匹配，中文姓名乱码，两份中文存档读回同一进度 | 交互输入采用控制台字符集，重定向输入使用 UTF-8，拒绝含解码替换字符的命令 | 代码页 936 和 65001 下姓名均正确，两份存档分别恢复到正门和酒吧 |
| BUG-002（SYS-03） | 输入结束后仍读取下一行，抛出 `NoSuchElementException` | 在游戏主循环中通过 `hasNextCommand()` 判断是否还有输入 | 三种结束输入的情况均正常退出，存档可读 |
| BUG-003（SYS-09） | 部分命令未检查多余参数，输入 `drop all except key` 仍会清空背包 | 在 `go`、`take`、`drop` 和 `eat` 执行前校验参数 | 错误命令被拒绝，地图和钥匙仍在背包中，共重 55 克 |
| BUG-004（SYS-16） | 名称校验遗漏不换行空格和零宽空格，导致空白姓名或外观相同的存档名 | 统一 `name`、`save` 和 `load` 的校验规则，拒绝含上述字符的名称 | 无效名称均被拒绝，原姓名及存档保持不变 |

### 4. 系统测试结果

0.8.1 版本修复上述缺陷后，4 组用例均复测通过。随着校园探索、本地账号及自动存档功能的扩充，新增 13 组用例。1.3.0 版本的 **29 组系统测试全部通过**，覆盖全部 22 个游戏命令。
