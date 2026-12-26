package cn.edu.whut.sept.zuul;

/**
 * 保存一次玩家输入的解析结果，供 {@link Game} 分派命令.
 *
 * <p>{@link Parser} 用两个字符串分别表示命令词和可选参数。
 * 例如，输入 {@code go east} 时，命令词为 {@code go}，第二个单词为 {@code east}。
 * {@link #isUnknown()} 判断命令能否识别，{@link #hasSecondWord()} 判断是否带参数。
 * {@link #hasExtraWords()} 说明参数后是否还有输入，供需要限制参数数量的处理器使用。
 *
 * @author 彭鸿伟
 * @version 1.0.0
 */
public class Command {
    /** 已识别的命令词，输入为空或命令词未知时为 {@code null}. */
    private final String commandWord;

    /** 输入中的第二个单词，未提供时为 {@code null}. */
    private final String secondWord;

    /** 有效件数，省略时为一，无效时为零. */
    private final int quantity;

    /** 第二个单词之后是否还有其他单词. */
    private final boolean extraWords;

    /**
     * 使用解析器提供的命令词和第二个单词创建命令对象.
     *
     * <p>命令词的合法性由解析器检查。本构造方法保留传入的两个值，
     * 即使命令词未知，第二个单词也可能存在。
     *
     * @param firstWord 已识别的命令词，无法识别时为 {@code null}
     * @param argument 输入中的第二个单词，未提供时为 {@code null}
     */
    public Command(final String firstWord, final String argument) {
        this(firstWord, argument, false);
    }

    /**
     * 记录解析结果及是否存在多余参数，不保存多余单词的内容.
     *
     * @param firstWord 已识别的命令词，未知命令对应 {@code null}
     * @param argument 命令词后的第一个参数，未提供时为 {@code null}
     * @param moreWords 第二个单词后是否仍有其他单词
     */
    Command(final String firstWord, final String argument,
            final boolean moreWords) {
        this(firstWord, argument, moreWords ? "" : null);
    }

    /**
     * 保留可选的数量字段，其他命令仍可拒绝多余参数.
     *
     * @param firstWord 命令词
     * @param argument 主参数
     * @param count 数量文本，未提供时为 null
     */
    Command(final String firstWord, final String argument,
            final String count) {
        commandWord = firstWord;
        secondWord = argument;
        extraWords = count != null;
        quantity = extraWords ? parseCount(count) : 1;
    }

    /**
     * 检查正整数数量，不截断超出范围的值.
     *
     * @param count 数量文本
     * @return 件数，格式错误或越界时为零
     */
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

    /**
     * 获取取放命令的件数.
     *
     * @return 缺省为一，无效为零
     */
    int getQuantity() {
        return quantity;
    }

    /**
     * 获取用于分派命令的命令词.
     *
     * @return 已识别的命令词，命令未知时返回 {@code null}
     */
    public String getCommandWord() {
        return commandWord;
    }

    /**
     * 获取命令词之后的第一个参数，例如移动命令中的方向.
     *
     * @return 输入中的第二个单词，未提供时返回 {@code null}
     */
    public String getSecondWord() {
        return secondWord;
    }

    /**
     * 判断当前命令是否为未知命令.
     *
     * @return 命令词为 {@code null} 时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isUnknown() {
        return (commandWord == null);
    }

    /**
     * 判断命令是否带有第二个单词，不检查该参数对当前命令是否有效.
     *
     * @return 第二个单词存在时返回 {@code true}，否则返回 {@code false}
     */
    public boolean hasSecondWord() {
        return (secondWord != null);
    }

    /**
     * 判断本行是否包含两个或更多参数.
     *
     * @return 输入中包含第三个单词时返回 {@code true}
     */
    boolean hasExtraWords() {
        return extraWords;
    }

    /**
     * 检查命令是否只带一个可用作玩家姓名或存档名的参数.
     *
     * <p>拒绝空白、控制字符和零宽空格。不删除名称中的字符，
     * 避免将粘贴的名称误认为另一个已有存档的名称。
     *
     * @return 名称非空且通过检查时返回 {@code true}
     */
    boolean hasValidNameArgument() {
        return !extraWords && secondWord != null && !secondWord.isEmpty()
                && secondWord.codePoints().noneMatch(c ->
                        Character.isWhitespace(c) || Character.isSpaceChar(c)
                        || Character.isISOControl(c) || c == '\u200B');
    }
}
