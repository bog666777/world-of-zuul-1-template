package cn.edu.whut.sept.zuul;

import java.io.ByteArrayInputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Scanner;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 对 {@link Parser} 类的命令解析功能进行单元测试.
 *
 * <p>通过构造方法传入命令注册表及包含测试数据的输入读取器，
 * 验证命令词与参数的解析结果，以及解析器能否识别多余参数。
 * 使用不同编码的字节流验证中文参数及解码失败后的命令处理。
 *
 * @author 彭鸿伟
 * @version 0.8.1-SNAPSHOT
 */
final class ParserTest {

    /** 用于识别合法命令词的命令注册表. */
    private final CommandWords commands;

    /** 为每个解析测试创建独立的命令注册表. */
    ParserTest() {
        commands = new CommandWords();
    }

    /** 验证使用匹配的字符集读取命令时，中文姓名和存档名均保留原文. */
    @Test
    void testChineseArgumentsInBothEncodings() {
        String lines = "name 小林\r\nsave 春天\r\nload 秋天";
        for (Charset charset : List.of(Charset.forName("GBK"),
                StandardCharsets.UTF_8)) {
            byte[] bytes = lines.getBytes(charset);
            try (Scanner reader = new Scanner(
                    new ByteArrayInputStream(bytes), charset)) {
                Parser parser = new Parser(commands, reader);
                for (String name : List.of("小林", "春天", "秋天")) {
                    Command command = parser.getCommand();
                    Assertions.assertFalse(command.isUnknown());
                    Assertions.assertEquals(name, command.getSecondWord());
                    Assertions.assertFalse(command.hasExtraWords());
                }
            }
        }
    }

    /** 验证误用 UTF-8 读取 GBK 输入时拒绝乱码命令，并能继续解析下一行. */
    @Test
    void testRejectMisdecodedCommands() {
        byte[] bytes = "name 小林\nsave 春天\nload 秋天\nlook\n"
                .getBytes(Charset.forName("GBK"));
        try (Scanner reader = new Scanner(new ByteArrayInputStream(bytes),
                StandardCharsets.UTF_8)) {
            Parser parser = new Parser(commands, reader);
            for (String word : List.of("name", "save", "load")) {
                Command rejected = parser.getCommand();
                Assertions.assertTrue(rejected.isUnknown(), word);
                Assertions.assertFalse(rejected.hasSecondWord(), word);
            }
            Assertions.assertEquals("look",
                    parser.getCommand().getCommandWord());
        }
    }

    /**
     * 验证带有方向参数的移动命令能够被正确解析.
     */
    @Test
    void testCommandWithArgument() {
        try (Scanner input = new Scanner("  go   east  \n")) {
            Parser parser = new Parser(commands, input);
            Command command = parser.getCommand();

            Assertions.assertEquals("go", command.getCommandWord());
            Assertions.assertEquals("east", command.getSecondWord());
            Assertions.assertFalse(command.isUnknown());
            Assertions.assertFalse(command.hasExtraWords());
            Assertions.assertTrue(command.hasSecondWord());
        }
    }

    /**
     * 验证无参数命令不会将下一行的输入读取为当前命令的参数.
     */
    @Test
    void testCommandWithoutArgument() {
        try (Scanner input = new Scanner("help\ngo west\n")) {
            Parser parser = new Parser(commands, input);

            Command first = parser.getCommand();

            Assertions.assertEquals("help", first.getCommandWord());
            Assertions.assertNull(first.getSecondWord());
            Assertions.assertFalse(first.isUnknown());
            Assertions.assertFalse(first.hasSecondWord());
            Assertions.assertFalse(first.hasExtraWords());

            Command second = parser.getCommand();

            Assertions.assertEquals("go", second.getCommandWord());
            Assertions.assertEquals("west", second.getSecondWord());
        }
    }

    /** 验证多余参数只影响当前行，下一条命令仍能正常解析. */
    @Test
    void testExtraWordsOnOneLine() {
        String lines = "save  Lab  extra  words\nload\tLab  \n";
        try (Scanner input = new Scanner(lines)) {
            Parser parser = new Parser(commands, input);
            Command save = parser.getCommand();
            Assertions.assertEquals("save", save.getCommandWord());
            Assertions.assertEquals("Lab", save.getSecondWord());
            Assertions.assertTrue(save.hasExtraWords());

            Command load = parser.getCommand();
            Assertions.assertEquals("load", load.getCommandWord());
            Assertions.assertEquals("Lab", load.getSecondWord());
            Assertions.assertFalse(load.hasExtraWords());
        }
    }

    /**
     * 验证未知命令能够被识别，并保留输入中可能存在的参数.
     */
    @Test
    void testUnknownCommand() {
        try (Scanner input = new Scanner("unknown east\n")) {
            Parser parser = new Parser(commands, input);
            Command command = parser.getCommand();

            Assertions.assertTrue(command.isUnknown());
            Assertions.assertNull(command.getCommandWord());
            Assertions.assertTrue(command.hasSecondWord());
            Assertions.assertEquals("east", command.getSecondWord());
        }
    }

    /**
     * 验证仅包含空白字符的输入能够被正确处理.
     */
    @Test
    void testBlankInput() {
        try (Scanner input = new Scanner("   \t   \n")) {
            Parser parser = new Parser(commands, input);
            Command command = parser.getCommand();

            Assertions.assertTrue(command.isUnknown());
            Assertions.assertNull(command.getCommandWord());
            Assertions.assertNull(command.getSecondWord());
            Assertions.assertFalse(command.hasSecondWord());
        }
    }
}
