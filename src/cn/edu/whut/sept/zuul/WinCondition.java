package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 检查玩家能否在计算机管理办公室提交教材和实验报告.
 *
 * <p>每局游戏使用本局地图中的办公室和两件任务物品。
 * 即使其他房间的描述或其他物品的名称相同，也不能代替它们。
 * 检查只读取玩家当前的位置和背包内容，不消耗物品或结束游戏。
 *
 * @author 彭鸿伟
 * @version 0.7.0-SNAPSHOT
 */
final class WinCondition {

    /** 按玩家所在房间及携带的任务物品区分检查结果. */
    enum Result {
        /** 玩家尚未到达提交地点. */
        WRONG_ROOM,
        /** 背包中既没有教材，也没有实验报告. */
        MISSING_BOTH,
        /** 已携带实验报告，仍缺少教材. */
        MISSING_BOOK,
        /** 已携带教材，仍缺少实验报告. */
        MISSING_REPORT,
        /** 玩家在办公室内，且已携带两件任务物品. */
        READY
    }

    /** 接收教材和实验报告的办公室. */
    private final Room office;

    /** 本局游戏开始时放在讲堂的教材. */
    private final Item book;

    /** 本局游戏开始时放在实验室的实验报告. */
    private final Item report;

    /**
     * 使用地图初始化时创建的房间和物品设置胜利条件.
     *
     * @param destination 提交任务的办公室
     * @param textbook 需要携带的教材
     * @param labReport 需要携带的实验报告
     * @throws NullPointerException 如果房间或任一物品为 {@code null}
     * @throws IllegalArgumentException 如果教材和实验报告是同一件物品
     */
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

    /**
     * 先核对提交地点，再检查玩家此刻是否随身携带教材和实验报告.
     *
     * @param player 要检查的玩家
     * @return 地点错误、缺少的任务物品或已满足全部条件
     */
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
}
