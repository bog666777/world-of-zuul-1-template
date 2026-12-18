package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 表示一件具有名称、描述和重量的物品.
 *
 * <p>重量统一以克为单位。物品创建后属性保持不变，
 * 同名的不同物品可以存放在同一个房间中。
 *
 * @author 彭鸿伟
 * @version 0.2.0-SNAPSHOT
 */
public final class Item {

    /** 玩家识别物品时使用的名称. */
    private final String name;

    /** 说明物品外观或用途的文字. */
    private final String description;

    /** 物品的重量，单位为克. */
    private final int weightInGrams;

    /**
     * 创建一件物品，并去除名称和描述两端的空白字符.
     *
     * @param itemName 物品名称
     * @param itemDescription 物品描述
     * @param grams 物品的重量，单位为克
     * @throws NullPointerException 如果名称或描述为 {@code null}
     * @throws IllegalArgumentException 如果名称或描述为空白，或重量为负数
     */
    public Item(final String itemName, final String itemDescription,
                final int grams) {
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
    }

    /**
     * 获取物品的名称.
     *
     * @return 物品名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取物品的描述.
     *
     * @return 说明物品外观或用途的文字
     */
    public String getDescription() {
        return description;
    }

    /**
     * 获取物品的重量.
     *
     * @return 以克为单位的非负整数
     */
    public int getWeightInGrams() {
        return weightInGrams;
    }
}
