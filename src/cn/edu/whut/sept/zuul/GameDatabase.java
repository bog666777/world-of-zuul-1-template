package cn.edu.whut.sept.zuul;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import java.util.Objects;

/**
 * 打开游戏使用的 SQLite 数据库，首次连接时创建存档和用户设置表.
 *
 * <p>每次连接都启用外键检查。各项游戏进度按存档标识关联，
 * 用户设置单独保存，删除或替换存档时保留设置。
 * 调用方使用完连接后负责关闭连接。
 *
 * @author 彭鸿伟
 * @version 1.2.0
 */
final class GameDatabase {
    /** 数据库文件头中的应用标识，对应字母 ZUUL. */
    private static final int APPLICATION_ID = 0x5A55554C;

    /** 当前支持的数据库表结构版本. */
    private static final int SCHEMA_VERSION = 4;

    /** 存档时间戳首次使用的版本号. */
    private static final int TIMESTAMP_SCHEMA = 4;

    /** 本地账号表首次使用的版本号. */
    private static final int ACCOUNT_SCHEMA = 3;

    /**
     * 每份存档记录一名玩家，允许先写入存档信息，再写入其房间清单.
     * 提交事务时，当前位置必须属于同一份存档的房间清单。
     */
    private static final String CREATE_SAVE = String.join(" ",
            "CREATE TABLE game_save (",
            "slot TEXT PRIMARY KEY CHECK (length(trim(slot)) > 0),",
            "player_name TEXT NOT NULL CHECK (length(trim(player_name)) > 0),",
            "current_room_id TEXT NOT NULL,",
            "max_weight INTEGER NOT NULL CHECK (max_weight >= 0),",
            "FOREIGN KEY (slot, current_room_id)",
            "REFERENCES saved_room(slot, room_id)",
            "DEFERRABLE INITIALLY DEFERRED",
            ") STRICT");

    /** 记录存档中的全部房间，使没有物品的房间也能恢复. */
    private static final String CREATE_ROOM = String.join(" ",
            "CREATE TABLE saved_room (",
            "slot TEXT NOT NULL REFERENCES game_save(slot) ON DELETE CASCADE,",
            "room_id TEXT NOT NULL CHECK (length(trim(room_id)) > 0),",
            "PRIMARY KEY (slot, room_id)",
            ") STRICT");

    /** 按回退顺序记录移动历史，序号从零开始，同一房间可以多次出现. */
    private static final String CREATE_HISTORY = String.join(" ",
            "CREATE TABLE room_history (",
            "slot TEXT NOT NULL,",
            "position INTEGER NOT NULL CHECK (position >= 0),",
            "room_id TEXT NOT NULL,",
            "PRIMARY KEY (slot, position),",
            "FOREIGN KEY (slot, room_id)",
            "REFERENCES saved_room(slot, room_id) ON DELETE CASCADE",
            ") STRICT");

    /**
     * 一件物品在同一存档中只能出现一次，房间标识为空表示物品在背包中.
     * 各房间和背包分别从零开始记录顺序，已食用的魔法饼干没有位置记录。
     */
    private static final String CREATE_ITEM = String.join(" ",
            "CREATE TABLE item_location (",
            "slot TEXT NOT NULL REFERENCES game_save(slot) ON DELETE CASCADE,",
            "item_id TEXT NOT NULL CHECK (length(trim(item_id)) > 0),",
            "room_id TEXT,",
            "position INTEGER NOT NULL CHECK (position >= 0),",
            "PRIMARY KEY (slot, item_id),",
            "UNIQUE (slot, room_id, position),",
            "FOREIGN KEY (slot, room_id)",
            "REFERENCES saved_room(slot, room_id) ON DELETE CASCADE",
            ") STRICT");

    /** 房间标识为 NULL 时，单独约束同一背包中物品序号的唯一性. */
    private static final String CREATE_INVENTORY_INDEX = String.join(" ",
            "CREATE UNIQUE INDEX inventory_order",
            "ON item_location(slot, position) WHERE room_id IS NULL");

    /** 当前用户的设置按名称保存，独立于各份存档. */
    private static final String CREATE_SETTING = String.join(" ",
            "CREATE TABLE user_setting (",
            "setting_key TEXT PRIMARY KEY",
            "CHECK (length(trim(setting_key)) > 0),",
            "setting_value TEXT NOT NULL",
            ") STRICT");

    /** 本地身份索引只保存随机标识、盐及口令验证值. */
    private static final String CREATE_ACCOUNT = String.join(" ",
            "CREATE TABLE local_account (",
            "username TEXT PRIMARY KEY,",
            "profile_id TEXT NOT NULL UNIQUE,",
            "salt BLOB NOT NULL CHECK (length(salt) = 16),",
            "verifier BLOB NOT NULL CHECK (length(verifier) = 32)",
            ") STRICT");

    /** 首次连接时需要打开或创建的数据库文件. */
    private final Path file;

    /** 使用当前工作目录下的 {@code data/zuul.db} 保存游戏数据. */
    GameDatabase() {
        this(Path.of("data", "zuul.db"));
    }

    /**
     * 指定数据库文件，便于在独立目录中验证数据库操作.
     *
     * @param databaseFile 数据库文件路径
     * @throws NullPointerException 如果路径为 {@code null}
     * @throws IllegalArgumentException 如果路径指向文件系统根目录
     */
    GameDatabase(final Path databaseFile) {
        file = Objects.requireNonNull(databaseFile, "databaseFile")
                .toAbsolutePath().normalize();
        if (file.getParent() == null) {
            throw new IllegalArgumentException("A database file is required.");
        }
    }

    /**
     * 判断数据库文件是否尚未创建，避免启动游戏时为读取默认设置而建库.
     *
     * @return 仅在确认文件不存在时返回 {@code true}
     */
    boolean isMissing() {
        return Files.notExists(file);
    }

    /**
     * 打开一个独立连接，必要时创建父目录和数据库表.
     *
     * <p>初始化空数据库并升级已知旧版本。遇到其他应用的数据库或未知版本时，
     * 关闭连接并报告错误，避免覆盖已有数据。
     *
     * @return 已启用外键检查并处于自动提交模式的连接，由调用方关闭
     * @throws SQLException 如果目录创建、数据库连接或初始化失败
     */
    Connection openConnection() throws SQLException {
        try {
            Files.createDirectories(file.getParent());
        } catch (IOException error) {
            throw new SQLException("Cannot create database directory.", error);
        }

        String url = "jdbc:sqlite:" + file.toUri().toASCIIString();
        Connection connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            if (readInt(statement, "PRAGMA foreign_keys") != 1) {
                throw new SQLException("Foreign keys are disabled.");
            }
            int app = readInt(statement, "PRAGMA application_id");
            int version = readInt(statement, "PRAGMA user_version");
            String hasSchema = "SELECT EXISTS(SELECT 1 FROM sqlite_schema)";
            boolean fresh = app == 0 && version == 0
                    && readInt(statement, hasSchema) == 0;
            if (!fresh && (app != APPLICATION_ID
                    || version < 1 || version > SCHEMA_VERSION)) {
                throw new SQLException("Unsupported Zuul database.");
            }
            if (version < SCHEMA_VERSION) {
                prepareSchema(connection, statement, version);
            }
            return connection;
        } catch (SQLException | RuntimeException error) {
            try {
                connection.close();
            } catch (SQLException closeError) {
                error.addSuppressed(closeError);
            }
            throw error;
        }
    }

    /**
     * 读取数据库标识、版本或连接配置等单个整数结果.
     *
     * @param statement 当前连接的语句对象
     * @param sql 返回一个整数的固定查询
     * @return 查询得到的整数
     * @throws SQLException 如果查询失败或未返回结果
     */
    private static int readInt(final Statement statement, final String sql)
            throws SQLException {
        try (ResultSet result = statement.executeQuery(sql)) {
            if (!result.next()) {
                throw new SQLException("Missing database information.");
            }
            return result.getInt(1);
        }
    }

    /**
     * 在同一事务中创建或升级表结构，原有存档保留对应的校园版本.
     *
     * @param connection 新打开的数据库连接
     * @param statement 该连接上用于执行建表语句的对象
     * @param version 原有表结构版本，新库为零
     * @throws SQLException 如果建表或提交失败
     */
    private static void prepareSchema(final Connection connection,
                                      final Statement statement,
                                      final int version)
            throws SQLException {
        connection.setAutoCommit(false);
        try {
            if (version == 0) {
                statement.executeUpdate(CREATE_SAVE);
                statement.executeUpdate(CREATE_ROOM);
                statement.executeUpdate(CREATE_HISTORY);
                statement.executeUpdate(CREATE_ITEM);
                statement.executeUpdate(CREATE_INVENTORY_INDEX);
                statement.executeUpdate(CREATE_SETTING);
                statement.execute("PRAGMA application_id = "
                        + APPLICATION_ID);
            }
            if (version < 2) {
                statement.executeUpdate("ALTER TABLE game_save ADD COLUMN "
                        + "world_version INTEGER NOT NULL DEFAULT 1 "
                        + "CHECK (world_version IN (1, 2))");
                statement.executeUpdate("ALTER TABLE game_save ADD COLUMN "
                        + "locker_open INTEGER NOT NULL DEFAULT 0 "
                        + "CHECK (locker_open IN (0, 1))");
            }
            if (version < ACCOUNT_SCHEMA) {
                statement.executeUpdate(CREATE_ACCOUNT);
            }
            if (version < TIMESTAMP_SCHEMA) {
                statement.executeUpdate("ALTER TABLE game_save "
                        + "ADD COLUMN saved_at TEXT");
            }
            statement.execute("PRAGMA user_version = " + SCHEMA_VERSION);
            connection.commit();
        } catch (SQLException error) {
            try {
                connection.rollback();
            } catch (SQLException rollbackError) {
                error.addSuppressed(rollbackError);
            }
            throw error;
        }
        connection.setAutoCommit(true);
    }

    /**
     * 用系统生成的标识定位本地账号的存档库，不将玩家输入拼入路径.
     *
     * @param id 注册时分配的标识
     * @return 当前数据目录中独立的游戏数据库
     */
    GameDatabase profile(final UUID id) {
        Objects.requireNonNull(id, "id");
        return new GameDatabase(file.resolveSibling("profile-" + id + ".db"));
    }
}
