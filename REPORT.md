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
