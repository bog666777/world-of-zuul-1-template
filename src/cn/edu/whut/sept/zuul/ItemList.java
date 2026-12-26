package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 按首次出现的顺序合并同规格物品，仅用于显示，不改变存档标识.
 *
 * @author 彭鸿伟
 * @version 1.1.0-SNAPSHOT
 */
final class ItemList {

    /** 不允许实例化工具类. */
    private ItemList() {
    }

    /**
     * 按名称、单重及描述分组，显示每组总重.
     *
     * @param game 输出目标
     * @param items 待显示的物品
     * @param detail 是否显示物品描述
     */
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
}
