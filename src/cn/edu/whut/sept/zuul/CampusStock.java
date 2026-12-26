package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.Map;

/**
 * 校园新增物品的规格和初始位置，新局和旧存档升级共用同一清单.
 *
 * @author 彭鸿伟
 * @version 1.1.0-SNAPSHOT
 */
enum CampusStock {

    /** 正门的折叠伞. */
    UMBRELLA("outside", "umbrella",
            "Rain beads on the red fabric.", 180, 1),
    /** 讲堂的粉笔. */
    CHALK("theater", "chalk", "White chalk for the board.", 5, 3),
    /** 讲台上的话筒. */
    MIC("theater", "microphone", "A wireless microphone.", 160, 1),
    /** 酒吧的骰子. */
    DICE("pub", "dice", "A six-sided die.", 8, 2),
    /** 酒吧的空瓶. */
    BOTTLE("pub", "bottle", "An empty glass bottle.", 200, 2),
    /** 实验室的存储设备. */
    USB("lab", "usb",
            "A strip of tape reads FINAL_final.", 10, 2),
    /** 实验室的键盘. */
    KEYBOARD("lab", "keyboard",
            "The space bar is worn smooth.", 720, 1),
    /** 办公室的笔. */
    PEN("office", "pen", "A blue ink pen.", 10, 3),
    /** 办公室的笔记本. */
    NOTEBOOK("office", "notebook",
            "A penciled cat naps on a bar graph.", 110, 1),
    /** 办公室的文件夹. */
    FOLDER("office", "folder", "A green file folder.", 40, 1);

    /** 初始房间标识. */
    private final String room;

    /** 名称同时是固定编号的前缀. */
    private final String name;

    /** 查看物品时显示的描述. */
    private final String description;

    /** 每件的克数. */
    private final int weight;

    /** 初始件数. */
    private final int count;

    /**
     * 定义一类物品.
     *
     * @param location 初始位置
     * @param label 物品名称
     * @param note 描述
     * @param grams 单重
     * @param amount 数量
     */
    CampusStock(final String location, final String label, final String note,
                final int grams, final int amount) {
        room = location;
        name = label;
        description = note;
        weight = grams;
        count = amount;
    }

    /**
     * 在新校园中为每件物品单独建立对象.
     *
     * @param rooms 以固定标识索引的房间
     * @param items 全部物品的索引
     */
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

    /**
     * 给旧版存档补入新物品，不移动旧物品，缺失的房间交给快照检查.
     *
     * @param rooms 读出的房间清单
     */
    static void upgrade(final Map<String, List<String>> rooms) {
        for (CampusStock stock : values()) {
            List<String> contents = rooms.get(stock.room);
            if (contents != null) {
                for (int i = 1; i <= stock.count; i++) {
                    contents.add(stock.name + "_" + i);
                }
            }
        }
    }
}
