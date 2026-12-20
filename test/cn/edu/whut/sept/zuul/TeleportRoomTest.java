package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证 {@link TeleportRoom} 的目标选择及候选房间配置.
 *
 * <p>按顺序指定目标索引，记录每次随机选择的候选数量，
 * 以便检查进入次数、选择范围和重复房间的处理结果。
 *
 * @author 彭鸿伟
 * @version 0.6.0-SNAPSHOT
 */
final class TeleportRoomTest {

    /** 用于检查候选顺序的第一个房间. */
    private final Room hall = new Room("in a hall");

    /** 用于检查候选顺序的第二个房间. */
    private final Room lab = new Room("in a lab");

    /** 每次调用随机数生成器时传入的候选数量. */
    private final List<Integer> bounds = new ArrayList<>();

    /** 依次选择各个候选房间，到达末尾后从头开始. */
    private final Random random = new Random(0) {
        /**
         * 记录本次候选数量并返回指定范围内的下一个索引.
         *
         * @param bound 可供选择的房间数量
         * @return 当前进入次数对应的目标索引
         */
        @Override
        public int nextInt(final int bound) {
            int index = bounds.size() % bound;
            bounds.add(bound);
            return index;
        }
    };

    /** 为每个用例单独创建房间和随机数生成器. */
    TeleportRoomTest() {
    }

    /** 验证查询出口不触发传送，每次进入传送房间只选择一次目标. */
    @Test
    void testOneDrawPerEntry() {
        Room portal = new TeleportRoom("in a portal",
                List.of(hall, lab), random);
        hall.setExit("east", portal);
        Assertions.assertSame(portal, hall.getExit("east"));
        Assertions.assertTrue(bounds.isEmpty());

        Assertions.assertSame(hall, portal.enter());
        Assertions.assertEquals(List.of(2), bounds);
        Assertions.assertSame(lab, portal.enter());
        Assertions.assertEquals(List.of(2, 2), bounds);
    }

    /** 验证重复房间只保留首次出现的位置，之后修改原列表不影响传送. */
    @Test
    void testDistinctDestinationsAreCopied() {
        List<Room> rooms = new ArrayList<>(List.of(lab, lab, hall));
        Room portal = new TeleportRoom("in a portal", rooms, random);
        rooms.clear();
        rooms.add(portal);

        Assertions.assertSame(lab, portal.enter());
        Assertions.assertSame(hall, portal.enter());
        Assertions.assertEquals(List.of(2, 2), bounds);
    }

    /** 验证只有一个目标时，重复进入后仍到达同一个房间. */
    @Test
    void testSingleDestination() {
        Room portal = new TeleportRoom("in a portal",
                List.of(lab), random);

        Assertions.assertSame(lab, portal.enter());
        Assertions.assertSame(lab, portal.enter());
    }

    /** 验证不能使用空列表，也不能将其他传送房间设为目标. */
    @Test
    void testInvalidDestinations() {
        Room portal = new TeleportRoom("in a portal",
                List.of(lab), random);
        List<Room> mixed = List.of(hall, portal);

        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new TeleportRoom("in a portal", List.of(), random));
        Assertions.assertThrows(IllegalArgumentException.class,
                () -> new TeleportRoom("in a portal", mixed, random));
    }

    /** 验证候选列表、其中的房间和随机数生成器均不能为 {@code null}. */
    @Test
    void testNullArguments() {
        List<Room> withNull = Arrays.asList(hall, null);
        List<Room> valid = List.of(lab);

        Assertions.assertThrows(NullPointerException.class,
                () -> new TeleportRoom("in a portal", null, random));
        Assertions.assertThrows(NullPointerException.class,
                () -> new TeleportRoom("in a portal", withNull, random));
        Assertions.assertThrows(NullPointerException.class,
                () -> new TeleportRoom("in a portal", valid, null));
    }
}
