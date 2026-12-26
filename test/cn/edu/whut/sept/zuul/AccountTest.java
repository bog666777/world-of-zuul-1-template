package cn.edu.whut.sept.zuul;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.UUID;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * 验证本地账号的注册、登录、切换及数据隔离.
 *
 * @author 彭鸿伟
 * @version 1.2.0-SNAPSHOT
 */
final class AccountTest extends DatabaseTestSupport {

    /** 契约规定的账号长度上限. */
    private static final int USER_MAX = 32;

    /** 契约规定的口令长度上限. */
    private static final int PASSWORD_MAX = 128;

    /** 仅在当前测试中使用的随机口令. */
    private final String password = UUID.randomUUID().toString();

    /** 创建测试实例. */
    AccountTest() {
    }

    /** 确认账号名限制、保留字及口令边界. */
    @Test
    void testValidation() {
        Assertions.assertTrue(AccountStore.accepts("小林_01"));
        Assertions.assertFalse(AccountStore.accepts("Guest"));
        Assertions.assertFalse(AccountStore.accepts("../name"));
        Assertions.assertFalse(AccountStore.accepts("x\u200B"));
        String longest = "x".repeat(USER_MAX);
        Assertions.assertFalse(AccountStore.accepts(longest + "x"));
        Assertions.assertTrue(AccountStore.accepts(longest));
        Assertions.assertFalse(AccountStore.validPassword(null));
        Assertions.assertFalse(AccountStore.validPassword(new char[0]));
        for (String invalid : new String[]{"1234567", "        ",
                "x".repeat(PASSWORD_MAX + 1), password + "\uFFFD"}) {
            Assertions.assertFalse(AccountStore.validPassword(
                    invalid.toCharArray()));
        }
        Assertions.assertTrue(AccountStore.validPassword(
                "x".repeat(PASSWORD_MAX).toCharArray()));
    }

    /**
     * 相同口令的两个账号使用独立随机盐和验证值.
     *
     * @throws SQLException 如果账号表读写失败
     */
    @Test
    void testIndependentSalts() throws SQLException {
        AccountStore store = new AccountStore(getDatabase());
        for (String id : new String[]{"Li", "Bo"}) {
            Assertions.assertTrue(store.register(id, password.toCharArray()));
        }
        String sql = "SELECT salt, verifier FROM local_account";
        try (Connection db = getDatabase().openConnection();
             Statement statement = db.createStatement();
             ResultSet rows = statement.executeQuery(sql)) {
            Assertions.assertTrue(rows.next());
            byte[] salt = rows.getBytes("salt");
            byte[] hash = rows.getBytes("verifier");
            Assertions.assertTrue(rows.next());
            Assertions.assertFalse(Arrays.equals(salt, rows.getBytes("salt")));
            Assertions.assertFalse(Arrays.equals(hash,
                    rows.getBytes("verifier")));
            Assertions.assertFalse(rows.next());
        }
    }

    /** 不能通过重复注册修改已有账号口令，响应中不包含输入的口令. */
    @Test
    void testDuplicateRegistration() {
        String other = UUID.randomUUID().toString();
        String log = session("register A", password, "register A", other,
                "login A", other, "login A", password, "settings");
        Assertions.assertTrue(log.contains("Account already exists"));
        Assertions.assertTrue(log.contains("Account or password incorrect"));
        Assertions.assertTrue(log.contains("Account: A"));
        Assertions.assertFalse(log.contains(password));
        Assertions.assertFalse(log.contains(other));
    }

    /** 登录失败时保留原身份、位置、背包和移动历史. */
    @Test
    void testFailedLogin() {
        String log = session("take map", "go east", "login missing",
                password, "map", "back", "map");
        Assertions.assertTrue(log.contains("Account or password incorrect"));
        Assertions.assertTrue(log.contains("You are here: theater"));
        Assertions.assertTrue(log.contains("You are here: outside"));
    }

    /** 注册和登录命令拒绝多余输入，口令缺失时正常结束. */
    @Test
    void testInputRecovery() {
        String log = session("login A extra", "register ../bad", "logout",
                "register A", "short", "settings", "login A");
        Assertions.assertTrue(log.contains("Type 'login <account>'"));
        Assertions.assertTrue(log.contains("Type 'register <account>'"));
        Assertions.assertTrue(log.contains("Already playing as a guest"));
        Assertions.assertTrue(log.contains("nonblank password"));
        Assertions.assertTrue(log.contains("Current player: Player"));
        Assertions.assertTrue(log.contains("operation cancelled"));
    }

    /** 登录时显示账号与角色姓名，退出后恢复游客设置及存档. */
    @Test
    void testGuestAndAccount() {
        session("name Visitor", "go west", "save A", "register 林", password,
                "login 林", password, "name Student", "autolook on",
                "go east", "save A", "quit");
        String log = session("login 林", password, "settings", "load A",
                "logout", "settings", "load A");
        Assertions.assertTrue(log.contains("Account: 林\n"
                + "Current player: Student"));
        Assertions.assertTrue(log.contains("Auto-look: on"));
        Assertions.assertTrue(log.contains("in a lecture theater."));
        String guest = log.substring(log.indexOf("Logged out."));
        Assertions.assertTrue(guest.contains("Current player: Visitor"));
        Assertions.assertTrue(guest.contains("Auto-look: off"));
        Assertions.assertTrue(guest.contains("in the campus pub."));
    }

    /** 两个账号可以使用同名存档，默认名、背包和回退路线各自独立. */
    @Test
    void testTwoProfiles() {
        session("register A", password, "register B", password,
                "login A", password, "name Alpha", "take key", "go south",
                "save", "logout", "login B", password, "go west", "save");
        String first = session("login A", password, "load", "items", "back");
        String second = session("login B", password, "load", "items",
                "settings");
        Assertions.assertTrue(first.contains("in a computing lab."));
        Assertions.assertTrue(first.contains("Backpack total: 35 g"));
        Assertions.assertTrue(first.lastIndexOf("main entrance")
                > first.indexOf("Backpack total: 35 g"));
        Assertions.assertTrue(second.contains("in the campus pub."));
        Assertions.assertTrue(second.contains("Backpack total: 0 g"));
        Assertions.assertTrue(second.contains("Current player: Player"));
    }

    /** 已经登录时不能用额外参数退出或直接切换身份. */
    @Test
    void testAuthenticatedCommands() {
        String log = session("register A", password, "login A", password,
                "logout now", "login B", "settings");
        Assertions.assertTrue(log.contains("Type 'logout' without"));
        Assertions.assertTrue(log.contains("before switching accounts"));
        Assertions.assertTrue(log.contains("Account: A"));
    }

    /**
     * 账号库不可用时仍能继续游客游戏.
     *
     * @throws SQLException 如果准备损坏的数据库失败
     */
    @Test
    void testUnavailableRegistry() throws SQLException {
        executeSql("DROP TABLE local_account");
        String log = session("go east", "register A", password, "look");
        Assertions.assertTrue(log.contains("Account unavailable."));
        Assertions.assertTrue(log.lastIndexOf("lecture theater")
                > log.indexOf("Account unavailable."));
    }
}
