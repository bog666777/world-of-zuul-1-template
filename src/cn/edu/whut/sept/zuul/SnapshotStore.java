package cn.edu.whut.sept.zuul;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * 在 SQLite 中保存和读取指定标识的游戏快照.
 *
 * <p>每次操作使用独立连接和一个事务，保证读到的各项数据属于同一次保存。
 * 存档只记录固定标识，读取时不修改游戏。恢复时由 {@link GameSnapshot}
 * 对照本局地图检查移动路线、物品归属和负重状态。
 *
 * @author 彭鸿伟
 * @version 1.3.0
 */
final class SnapshotStore {
    /** 提供已启用外键检查的数据库连接. */
    private final GameDatabase database;

    /** 当前存档的标识，同一数据库可以保存多份进度. */
    private final String slot;

    /**
     * 指定存档所在的数据库及其标识，实际读写时才打开连接.
     *
     * @param source 游戏使用的数据库
     * @param saveSlot 要保存或读取的存档标识
     * @throws NullPointerException 如果任一参数为 {@code null}
     * @throws IllegalArgumentException 如果存档标识为空白
     */
    SnapshotStore(final GameDatabase source, final String saveSlot) {
        database = Objects.requireNonNull(source, "source");
        slot = Objects.requireNonNull(saveSlot, "saveSlot");
        if (slot.isBlank()) {
            throw new IllegalArgumentException("A save slot is required.");
        }
    }

    /**
     * 保存游戏进度，已有同名存档时整体替换，保留其他存档和用户设置.
     *
     * @param snapshot 由 {@link Game#createSnapshot()} 创建的游戏快照
     * @throws NullPointerException 如果快照为 {@code null}
     * @throws SQLException 如果数据库连接、写入或事务提交失败
     */
    void save(final GameSnapshot snapshot) throws SQLException {
        Objects.requireNonNull(snapshot, "snapshot");
        inTransaction(connection -> {
            replaceSave(connection, snapshot);
            writeRooms(connection, snapshot);
            writeHistory(connection, snapshot.getRoomHistory());
            return null;
        });
    }

    /**
     * 读取指定存档，保留空房间、回退顺序和每处的物品顺序.
     *
     * @return 读取的快照，未找到存档时返回 {@link Optional#empty()}
     * @throws SQLException 如果数据库访问失败或存档中的记录不一致
     */
    Optional<GameSnapshot> load() throws SQLException {
        return inTransaction(this::readSnapshot);
    }

    /**
     * 在同一事务中执行的存档操作.
     *
     * @param <T> 操作结果类型
     */
    @FunctionalInterface
    private interface Operation<T> {
        /**
         * 使用当前事务的连接执行操作.
         *
         * @param connection 当前连接
         * @return 操作结果
         * @throws SQLException 如果读写失败
         */
        T run(Connection connection) throws SQLException;
    }

    /**
     * 在全部步骤成功后提交，失败时回滚并保留原始异常.
     *
     * @param operation 一次完整的保存或读取操作
     * @param <T> 操作结果类型
     * @return 事务提交后的操作结果
     * @throws SQLException 如果数据库操作失败
     */
    private <T> T inTransaction(final Operation<T> operation)
            throws SQLException {
        try (Connection connection = database.openConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = operation.run(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        }
    }

    /**
     * 级联清除当前存档的旧记录，再写入玩家信息和当前位置.
     *
     * @param connection 当前连接
     * @param snapshot 要保存的快照
     * @throws SQLException 如果替换失败
     */
    private void replaceSave(final Connection connection,
                             final GameSnapshot snapshot) throws SQLException {
        String delete = "DELETE FROM game_save WHERE slot = ?";
        String insert = "INSERT INTO game_save "
                + "(slot, player_name, current_room_id, max_weight, "
                + "world_version, locker_open, saved_at) "
                + "VALUES (?, ?, ?, ?, 2, ?, "
                + "strftime('%Y-%m-%dT%H:%M:%fZ','now'))";
        try (PreparedStatement remove = connection.prepareStatement(delete);
             PreparedStatement save = connection.prepareStatement(insert)) {
            remove.setString(1, slot);
            remove.executeUpdate();
            int index = 1;
            save.setString(index++, slot);
            save.setString(index++, snapshot.getPlayerName());
            save.setString(index++, snapshot.getCurrentRoomId());
            save.setInt(index++, snapshot.getMaxWeightInGrams());
            save.setBoolean(index, snapshot.isLockerOpen());
            insertRow(save);
        }
    }

    /**
     * 写入所有房间及其中的物品，并单独记录背包内容.
     *
     * @param connection 当前连接
     * @param snapshot 要保存的快照
     * @throws SQLException 如果写入失败
     */
    private void writeRooms(final Connection connection,
                            final GameSnapshot snapshot) throws SQLException {
        String rooms = "INSERT INTO saved_room (slot, room_id) VALUES (?, ?)";
        String items = "INSERT INTO item_location "
                + "(slot, room_id, position, item_id) VALUES (?, ?, ?, ?)";
        try (PreparedStatement room = connection.prepareStatement(rooms);
             PreparedStatement item = connection.prepareStatement(items)) {
            room.setString(1, slot);
            for (var entry : snapshot.getRoomItems().entrySet()) {
                room.setString(2, entry.getKey());
                insertRow(room);
                writeItems(item, entry.getKey(), entry.getValue());
            }
            writeItems(item, null, snapshot.getInventory());
        }
    }

    /**
     * 按列表顺序写入一个房间或背包中的物品.
     *
     * @param insert 写入物品位置的预编译语句
     * @param roomId 房间标识，背包使用 {@code null}
     * @param items 物品标识列表
     * @throws SQLException 如果写入失败
     */
    private void writeItems(final PreparedStatement insert, final String roomId,
                            final List<String> items) throws SQLException {
        int position = 0;
        for (String item : items) {
            int index = 1;
            insert.setString(index++, slot);
            insert.setObject(index++, roomId, Types.VARCHAR);
            insert.setInt(index++, position++);
            insert.setString(index, item);
            insertRow(insert);
        }
    }

    /**
     * 从最近离开的房间开始记录历史，多次经过同一房间时分别记录.
     *
     * @param connection 当前连接
     * @param history 按回退顺序排列的房间标识列表
     * @throws SQLException 如果写入失败
     */
    private void writeHistory(final Connection connection,
                              final List<String> history) throws SQLException {
        String sql = "INSERT INTO room_history "
                + "(slot, position, room_id) VALUES (?, ?, ?)";
        try (PreparedStatement insert = connection.prepareStatement(sql)) {
            int position = 0;
            for (String room : history) {
                int index = 1;
                insert.setString(index++, slot);
                insert.setInt(index++, position++);
                insert.setString(index, room);
                insertRow(insert);
            }
        }
    }

    /**
     * 检查预期的一条记录是否写入，防止语句被忽略时提交不完整的存档.
     *
     * @param insert 已绑定参数的单行插入语句
     * @throws SQLException 如果执行失败或实际写入的行数不为一
     */
    private static void insertRow(final PreparedStatement insert)
            throws SQLException {
        if (insert.executeUpdate() != 1) {
            throw new SQLException("Incomplete save. Expected one row.");
        }
    }

    /**
     * 读取玩家信息和关联记录，检查整数范围及当前位置.
     *
     * @param connection 当前连接
     * @return 包含快照的结果，存档不存在时为空
     * @throws SQLException 如果读取失败或玩家记录无效
     */
    private Optional<GameSnapshot> readSnapshot(final Connection connection)
            throws SQLException {
        String sql = "SELECT player_name, current_room_id, max_weight, "
                + "world_version, locker_open "
                + "FROM game_save WHERE slot = ?";
        String name;
        String location;
        long limit;
        boolean legacy;
        boolean unlocked;
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, slot);
            try (ResultSet row = query.executeQuery()) {
                if (!row.next()) {
                    return Optional.empty();
                }
                name = row.getString("player_name");
                location = row.getString("current_room_id");
                limit = row.getLong("max_weight");
                legacy = row.getInt("world_version") == 1;
                unlocked = row.getBoolean("locker_open");
            }
        }

        Map<String, List<String>> rooms = readRooms(connection);
        if (name.isBlank() || limit < 0 || limit > Integer.MAX_VALUE
                || !rooms.containsKey(location)) {
            throw new SQLException("Invalid saved player data.");
        }
        List<String> history = readHistory(connection, rooms.keySet());
        List<String> inventory = readItems(connection, rooms);
        if (legacy) {
            CampusStock.upgrade(rooms);
        }
        return Optional.of(new GameSnapshot(name, location, (int) limit,
                history, inventory, rooms, unlocked));
    }

    /** 处理查询结果中的当前一行，游标由查询方法移动. */
    @FunctionalInterface
    private interface RowReader {
        /**
         * 将当前行的内容读入快照所需的集合.
         *
         * @param row 已定位到当前记录的结果集
         * @throws SQLException 如果读取失败或记录无效
         */
        void read(ResultSet row) throws SQLException;
    }

    /**
     * 在当前事务中查询指定存档的多条记录，按查询顺序逐行处理.
     *
     * @param connection 当前连接
     * @param sql 仅以存档标识为参数的查询语句
     * @param reader 负责读取和检查每行数据的操作
     * @throws SQLException 如果查询失败或记录无效
     */
    private void forEachRow(final Connection connection, final String sql,
                            final RowReader reader) throws SQLException {
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setString(1, slot);
            try (ResultSet rows = query.executeQuery()) {
                while (rows.next()) {
                    reader.read(rows);
                }
            }
        }
    }

    /**
     * 先读取房间清单，为每个房间建立空列表，避免遗漏没有物品的房间.
     *
     * @param connection 当前连接
     * @return 各房间及待填充的物品列表
     * @throws SQLException 如果读取失败
     */
    private Map<String, List<String>> readRooms(final Connection connection)
            throws SQLException {
        String sql = "SELECT room_id FROM saved_room WHERE slot = ?";
        Map<String, List<String>> rooms = new HashMap<>();
        forEachRow(connection, sql, row ->
                rooms.put(row.getString("room_id"), new ArrayList<>()));
        return rooms;
    }

    /**
     * 按序号恢复移动历史，检查每一步的序号和房间标识.
     *
     * @param connection 当前连接
     * @param roomIds 当前存档的房间标识集合
     * @return 按回退顺序排列的房间标识列表
     * @throws SQLException 如果查询失败或历史记录无效
     */
    private List<String> readHistory(final Connection connection,
                                     final Set<String> roomIds)
            throws SQLException {
        String sql = "SELECT position, room_id FROM room_history "
                + "WHERE slot = ? ORDER BY position";
        List<String> history = new ArrayList<>();
        forEachRow(connection, sql, row -> {
            String room = row.getString("room_id");
            if (!roomIds.contains(room)
                    || row.getLong("position") != history.size()) {
                throw new SQLException("Invalid saved history.");
            }
            history.add(room);
        });
        return history;
    }

    /**
     * 按位置和序号读取物品，分别填充每个房间和背包的列表.
     *
     * @param connection 当前连接
     * @param rooms 当前存档的房间及其物品列表
     * @return 按拾取顺序排列的背包物品标识
     * @throws SQLException 如果查询失败或物品位置无效
     */
    private List<String> readItems(final Connection connection,
                                   final Map<String, List<String>> rooms)
            throws SQLException {
        String sql = "SELECT room_id, position, item_id FROM item_location "
                + "WHERE slot = ? ORDER BY room_id, position";
        List<String> inventory = new ArrayList<>();
        forEachRow(connection, sql, row -> {
            String room = row.getString("room_id");
            List<String> items = room == null ? inventory : rooms.get(room);
            if (items == null || row.getLong("position") != items.size()) {
                throw new SQLException("Invalid saved item order.");
            }
            items.add(row.getString("item_id"));
        });
        return inventory;
    }

    /**
     * 按保存时间从新到旧读取存档目录，旧存档没有时间时保留未知标记.
     *
     * @param source 当前玩家的数据库
     * @return 存档标识到 UTC 保存时间的有序映射
     * @throws SQLException 如果目录读取失败
     */
    static Map<String, String> listSaves(final GameDatabase source)
            throws SQLException {
        Map<String, String> entries = new LinkedHashMap<>();
        if (source.isMissing()) {
            return entries;
        }
        String sql = "SELECT slot, COALESCE(saved_at, 'unknown') AS stamp "
                + "FROM game_save ORDER BY saved_at DESC, slot";
        try (Connection db = source.openConnection();
             PreparedStatement query = db.prepareStatement(sql);
             ResultSet rows = query.executeQuery()) {
            while (rows.next()) {
                entries.put(rows.getString("slot"), rows.getString("stamp"));
            }
        }
        return entries;
    }
}
