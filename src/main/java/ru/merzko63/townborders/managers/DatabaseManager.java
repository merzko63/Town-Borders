package ru.merzko63.townborders.managers;

import ru.merzko63.townborders.TownBorders;
import ru.merzko63.townborders.models.Town;

import java.sql.*;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class DatabaseManager {
    private Connection connection;
    private final TownBorders plugin;

    public DatabaseManager(TownBorders plugin) {
        this.plugin = plugin;
        initDatabase();
    }

    private void initDatabase() {
        try {
            String dbType = plugin.getConfig().getString("database.type", "sqlite");
            if (dbType.equalsIgnoreCase("mysql")) {
                String host = plugin.getConfig().getString("database.mysql.host");
                int port = plugin.getConfig().getInt("database.mysql.port");
                String db = plugin.getConfig().getString("database.mysql.database");
                String user = plugin.getConfig().getString("database.mysql.user");
                String pass = plugin.getConfig().getString("database.mysql.password");
                connection = DriverManager.getConnection("jdbc:mysql://" + host + ":" + port + "/" + db + "?useSSL=false", user, pass);
            } else {
                connection = DriverManager.getConnection("jdbc:sqlite:" + plugin.getDataFolder() + "/towns.db");
            }
            createTables();
        } catch (SQLException e) {
            plugin.getLogger().severe("Ошибка БД: " + e.getMessage());
        }
    }

    private void createTables() throws SQLException {
        Statement st = connection.createStatement();
        st.execute("CREATE TABLE IF NOT EXISTS towns (id INTEGER PRIMARY KEY AUTOINCREMENT, name VARCHAR(64) UNIQUE, owner VARCHAR(36), color VARCHAR(7), created_at BIGINT)");
        st.execute("CREATE TABLE IF NOT EXISTS town_chunks (town_id INTEGER, world VARCHAR(64), x INTEGER, z INTEGER, FOREIGN KEY(town_id) REFERENCES towns(id) ON DELETE CASCADE)");
        st.close();
    }

    public CompletableFuture<Integer> createTown(String name, UUID owner, String color) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                PreparedStatement ps = connection.prepareStatement("INSERT INTO towns (name, owner, color, created_at) VALUES (?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, name);
                ps.setString(2, owner.toString());
                ps.setString(3, color);
                ps.setLong(4, System.currentTimeMillis());
                ps.executeUpdate();
                ResultSet rs = ps.getGeneratedKeys();
                return rs.next() ? rs.getInt(1) : -1;
            } catch (SQLException e) {
                e.printStackTrace();
                return -1;
            }
        });
    }

    public CompletableFuture<Void> updateTownColor(int townId, String newColor) {
        return CompletableFuture.runAsync(() -> {
            try {
                PreparedStatement ps = connection.prepareStatement("UPDATE towns SET color = ? WHERE id = ?");
                ps.setString(1, newColor);
                ps.setInt(2, townId);
                ps.executeUpdate();
                ps.close();
                plugin.getLogger().info("Updated color for town ID " + townId + " to " + newColor);
            } catch (SQLException e) {
                plugin.getLogger().severe("Failed to update town color: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    public CompletableFuture<List<Town>> getAllTowns() {
        return CompletableFuture.supplyAsync(() -> {
            List<Town> list = new ArrayList<>();
            try {
                PreparedStatement ps = connection.prepareStatement("SELECT * FROM towns");
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    Town town = new Town(rs.getInt("id"), rs.getString("name"),
                            UUID.fromString(rs.getString("owner")),
                            rs.getString("color"));
                    town.setCreatedAt(rs.getLong("created_at"));
                    loadChunks(town);
                    list.add(town);
                }
                rs.close();
                ps.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            return list;
        });
    }

    private void loadChunks(Town town) {
        try {
            PreparedStatement ps = connection.prepareStatement("SELECT world, x, z FROM town_chunks WHERE town_id=?");
            ps.setInt(1, town.getId());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                town.addChunk(rs.getString("world") + ";" + rs.getInt("x") + ";" + rs.getInt("z"));
            }
            rs.close();
            ps.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public CompletableFuture<Void> saveChunks(Town town) {
        return CompletableFuture.runAsync(() -> {
            try {
                PreparedStatement deleteStmt = connection.prepareStatement("DELETE FROM town_chunks WHERE town_id=" + town.getId());
                deleteStmt.executeUpdate();
                deleteStmt.close();

                PreparedStatement ps = connection.prepareStatement("INSERT INTO town_chunks (town_id, world, x, z) VALUES (?,?,?,?)");
                for (String chunk : town.getChunks()) {
                    String[] parts = chunk.split(";");
                    ps.setInt(1, town.getId());
                    ps.setString(2, parts[0]);
                    ps.setInt(3, Integer.parseInt(parts[1]));
                    ps.setInt(4, Integer.parseInt(parts[2]));
                    ps.addBatch();
                }
                ps.executeBatch();
                ps.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public CompletableFuture<Void> deleteTown(int id) {
        return CompletableFuture.runAsync(() -> {
            try {
                PreparedStatement ps = connection.prepareStatement("DELETE FROM towns WHERE id=" + id);
                ps.executeUpdate();
                ps.close();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        });
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) connection.close();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}