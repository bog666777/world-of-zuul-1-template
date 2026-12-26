package cn.edu.whut.sept.zuul;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证自动存档生命周期、时间戳及失败时的保护.
 *
 * @author 彭鸿伟
 * @version 1.3.0-SNAPSHOT
 */
final class AutoSaveTest extends DatabaseTestSupport {

    /** 创建测试实例. */
    AutoSaveTest() {
    }

    /** 检查只读命令及误输入不会创建或覆盖进度. */
    @Test
    void testIdleSession() {
        String empty = session("saves", "help", "quit");
        Assertions.assertTrue(empty.contains("No saved games yet."));
        Assertions.assertTrue(getDatabase().isMissing());
        session("go east", "take chalk 2", "quit");
        String idle = session("settings", "look", "saves", "go north",
                "continue now", "quit");
        Assertions.assertFalse(idle.contains("Progress auto-saved"));
        String log = session("continue", "items");
        Assertions.assertTrue(log.contains("in a lecture theater."));
        Assertions.assertTrue(log.contains("Backpack total: 10 g"));
        Assertions.assertFalse(log.contains("Progress auto-saved"));
    }

    /** 退出后恢复开柜状态、物品和回退路线. */
    @Test
    void testQuitAndContinue() {
        String saved = session("take key", "go west", "open locker",
                "drop key", "take dice 2", "quit");
        Assertions.assertTrue(saved.contains("Progress auto-saved."));
        String next = session("continue", "open locker", "items", "back");
        Assertions.assertTrue(next.contains("compass reads"));
        Assertions.assertTrue(next.contains("Backpack total: 16 g"));
        Assertions.assertTrue(next.lastIndexOf("main entrance")
                > next.indexOf("compass reads"));
    }

    /** 输入结束也会保存最后一个没有换行符的命令产生的结果. */
    @Test
    void testEndOfInput() {
        String saved = session("go south", "take report");
        Assertions.assertTrue(saved.contains("Progress auto-saved."));
        Assertions.assertFalse(saved.contains("Good bye."));
        String log = session("continue", "items");
        Assertions.assertTrue(log.contains("in a computing lab."));
        Assertions.assertTrue(log.contains("Backpack total: 80 g"));
    }

    /** 同名手动存档和默认存档不会与内部自动存档混淆. */
    @Test
    void testManualSlots() {
        session("save", "go west", "save auto", "back", "go south", "quit");
        String log = session("saves", "continue", "load auto", "load");
        Assertions.assertTrue(log.contains("- [continue] | "));
        Assertions.assertTrue(log.contains("- load auto | "));
        Assertions.assertTrue(log.contains("- load default | "));
        Assertions.assertTrue(log.contains(
                "Resumed your auto-save.\nYou are in a computing lab."));
        Assertions.assertTrue(log.contains("slot 'auto'.\n"
                + "You are in the campus pub."));
        Assertions.assertTrue(log.contains("slot 'default'.\n"
                + "You are outside"));
    }

    /**
     * 校验保存时间格式、未知时间回退和排序.
     *
     * @throws SQLException 如果存档目录读取失败
     */
    @Test
    void testSaveTimes() throws SQLException {
        session("save old", "save fresh");
        executeSql("UPDATE game_save SET saved_at = NULL WHERE slot='old'");
        Map<String, String> entries = SnapshotStore.listSaves(getDatabase());
        Assertions.assertEquals("fresh", entries.keySet().iterator().next());
        Assertions.assertEquals("unknown", entries.get("old"));
        Assertions.assertNotNull(Instant.parse(entries.get("fresh")));
    }

    /** 空存档、无效参数不会覆盖当前背包. */
    @Test
    void testMissingAutoSave() {
        String log = session("take map", "saves now", "continue now",
                "continue", "items");
        Assertions.assertTrue(log.contains("Type 'saves' without"));
        Assertions.assertTrue(log.contains("Type 'continue' without"));
        Assertions.assertTrue(log.contains("No auto-save yet."));
        Assertions.assertTrue(log.contains("Backpack total: 20 g"));
    }

    /** 登录、退出账号与重启分别写入当前身份的自动存档. */
    @Test
    void testSwitchAndResume() {
        String password = UUID.randomUUID().toString();
        session("register Lin", password, "go west", "login Lin", password,
                "go east", "take book", "logout");
        String log = session("continue", "login Lin", password, "continue",
                "items");
        Assertions.assertTrue(log.contains(
                "Resumed your auto-save.\nYou are in the campus pub."));
        Assertions.assertTrue(log.contains(
                "Resumed your auto-save.\nYou are in a lecture theater."));
        Assertions.assertTrue(log.contains("Backpack total: 650 g"));
    }

    /**
     * 自动保存失败时不切换身份，事务回滚后原进度仍然可用.
     *
     * @throws SQLException 如果测试触发器创建失败
     */
    @Test
    void testWriteFailure() throws SQLException {
        String password = UUID.randomUUID().toString();
        session("register F", password, "go west", "quit");
        executeSql("CREATE TRIGGER prevent_write BEFORE INSERT ON game_save "
                + "BEGIN SELECT RAISE(ABORT, 'temporary'); END");
        String log = session("take map", "go east", "login F", password,
                "map", "quit");
        Assertions.assertTrue(log.contains("Auto-save failed."));
        Assertions.assertFalse(log.contains("Logged in as F"));
        Assertions.assertTrue(log.contains("You are here: theater"));
        Assertions.assertTrue(session("continue").contains("campus pub."));
    }

    /**
     * 无效的自动存档不会部分覆盖新局进度.
     *
     * @throws SQLException 如果准备损坏存档失败
     */
    @Test
    void testInvalidAutoSave() throws SQLException {
        session("go south", "quit");
        executeSql("DELETE FROM item_location WHERE item_id = 'brass_key'");
        String log = session("take map", "go west", "continue", "map");
        Assertions.assertTrue(log.contains("Could not resume."));
        Assertions.assertTrue(log.contains("You are here: pub"));
    }

    /** 通关时不把已完成的游戏覆盖到自动存档中. */
    @Test
    void testVictoryKeepsCheckpoint() {
        session("go west", "quit");
        String win = session("go south", "take cookie", "eat cookie",
                "take report", "back", "go east", "take book", "back",
                "go south", "go east", "submit");
        Assertions.assertTrue(win.contains("You win!"));
        Assertions.assertFalse(win.contains("Progress auto-saved."));
        Assertions.assertTrue(session("continue").contains("campus pub."));
    }
}
