package cn.edu.whut.sept.zuul;

import java.util.Objects;

/**
 * 表示一件具有名称、描述和重量的物品.
 *
 * <p>重量统一以克为单位。物品创建后属性保持不变，
 * 同名的不同物品可以存放在同一个房间中。
 *
 * @author 彭鸿伟
 * @version 0.4.0-SNAPSHOT
 */
public final class Item {

    /** 拾取、丢弃和食用魔法饼干时使用的名称. */
    static final String COOKIE_NAME = "cookie";

    /** 一块魔法饼干的重量，单位为克. */
    private static final int COOKIE_WEIGHT = 50;

    /** 玩家识别物品时使用的名称. */
    private final String name;

    /** 说明物品外观或用途的文字. */
    private final String description;

    /** 物品的重量，单位为克. */
    private final int weightInGrams;

    /** 标记魔法饼干，避免将同名的普通物品误当作饼干食用. */
    private final boolean magicCookie;

    /**
     * 创建一件普通物品，并去除名称和描述两端的空白字符.
     *
     * @param itemName 物品名称
     * @param itemDescription 物品描述
     * @param grams 物品的重量，单位为克
     * @throws NullPointerException 如果名称或描述为 {@code null}
     * @throws IllegalArgumentException 如果名称或描述为空白，或重量为负数
     */
    public Item(final String itemName, final String itemDescription,
                final int grams) {
        this(itemName, itemDescription, grams, false);
    }

    /**
     * 设置物品的基本属性及魔法饼干标记.
     *
     * @param itemName 物品名称
     * @param itemDescription 物品描述
     * @param grams 物品的重量，单位为克
     * @param isCookie 是否为可提高负重上限的魔法饼干
     */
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

    /**
     * 为本局游戏创建一块魔法饼干.
     *
     * @return 可拾取并食用的魔法饼干
     */
    static Item createMagicCookie() {
        return new Item(COOKIE_NAME,
                "A magic cookie. Take it and eat it to carry more.",
                COOKIE_WEIGHT, true);
    }

    /**
     * 判断当前物品是否为魔法饼干.
     *
     * @return 由 {@link #createMagicCookie()} 创建时返回 {@code true}
     */
    boolean isMagicCookie() {
        return magicCookie;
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
