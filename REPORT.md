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
