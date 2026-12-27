package pi6.f1xal.ru;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Supplier;

 
                   
  
                                                                               
                                                                                
                                                                            
                                                 
  
                                                                   
              
                                            
                                                             
          
 
public class DatabaseManager {

    private final PiAuth plugin;
    private final ExecutorService executor;

    private volatile Connection connection;
    private volatile boolean shuttingDown;

    public DatabaseManager(PiAuth plugin) {
        this.plugin = plugin;
        this.executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "PiAuth-DB");
            t.setDaemon(true);
            return t;
        });
    }

    

                                                                
    public void connect() {
        try {
            Class.forName("org.sqlite.JDBC");
            String path = plugin.getDataFolder().getAbsolutePath() + "/piauth.db";
            Connection c = DriverManager.getConnection("jdbc:sqlite:" + path);
            try (Statement st = c.createStatement()) {
                
                st.execute("PRAGMA journal_mode=WAL");
                st.execute("PRAGMA synchronous=NORMAL");
                
                st.execute("PRAGMA busy_timeout=5000");
            }
            connection = c;
            createTables();
            migrateRegistrationIp();
            plugin.getLogger().info("SQLite database connected");
        } catch (Exception e) {
            connection = null;
            plugin.getSLF4JLogger().error("SQLite connect failed: {}", e.getMessage(), e);
        }
    }

    public void disconnect() {
        shuttingDown = true;
        executor.shutdownNow();
        Connection c = connection;
        if (c != null) {
            try {
                if (!c.isClosed()) c.close();
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("SQLite close failed: {}", e.getMessage(), e);
            }
        }
        plugin.getLogger().info("SQLite database disconnected");
    }

                                                                         
    private Connection conn() {
        Connection c = connection;
        if (c != null) {
            try {
                if (!c.isClosed()) return c;
            } catch (SQLException ignored) {
                
            }
        }
        try {
            String path = plugin.getDataFolder().getAbsolutePath() + "/piauth.db";
            c = DriverManager.getConnection("jdbc:sqlite:" + path);
            try (Statement st = c.createStatement()) {
                st.execute("PRAGMA journal_mode=WAL");
                st.execute("PRAGMA busy_timeout=5000");
            }
            connection = c;
        } catch (SQLException e) {
            plugin.getSLF4JLogger().error("SQLite reconnect failed: {}", e.getMessage(), e);
            return null;
        }
        return c;
    }

    private <T> CompletableFuture<T> submit(Supplier<T> task) {
        CompletableFuture<T> future = new CompletableFuture<>();
        if (shuttingDown) {
            future.complete(null);
            return future;
        }
        try {
            executor.execute(() -> {
                try {
                    future.complete(task.get());
                } catch (Throwable t) {
                    plugin.getSLF4JLogger().error("DB task failed: {}", t.getMessage(), t);
                    future.complete(null);
                }
            });
        } catch (RejectedExecutionException e) {
            future.complete(null);
        }
        return future;
    }

    

                                  
    private void createTables() {
        Connection c = connection;
        if (c == null) return;
        try (Statement stmt = c.createStatement()) {
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS players (" +
                "name TEXT PRIMARY KEY," +
                "password_hash TEXT NOT NULL," +
                "registered_at INTEGER," +
                "last_ip TEXT," +
                "reg_ip TEXT," +
                "total_logins INTEGER DEFAULT 0," +
                "session_until INTEGER DEFAULT 0)");

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS login_history (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT," +
                "ip TEXT," +
                "success INTEGER," +
                "timestamp INTEGER)");

            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS ip_history (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "ip TEXT NOT NULL," +
                "nickname TEXT NOT NULL," +
                "first_seen INTEGER," +
                "last_seen INTEGER," +
                "UNIQUE(ip, nickname))");

            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_ip_history_ip ON ip_history(ip)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_ip_history_nick ON ip_history(nickname)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_players_last_ip ON players(last_ip)");
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_players_reg_ip ON players(reg_ip)");
            
            
            stmt.executeUpdate("CREATE INDEX IF NOT EXISTS idx_login_history_fail ON login_history(name, success, timestamp)");
        } catch (SQLException e) {
            plugin.getSLF4JLogger().error("createTables failed: {}", e.getMessage(), e);
        }
    }

     
                                                                            
      
                                                                           
                                                                            
                                                                            
      
                                                                       
                                                                       
     
    private void migrateRegistrationIp() {
        Connection c = connection;
        if (c == null) return;
        try {
            if (!columnExists(c, "reg_ip")) {
                try (Statement st = c.createStatement()) {
                    st.executeUpdate("ALTER TABLE players ADD COLUMN reg_ip TEXT");
                }
            }

            
            
            
            try (Statement st = c.createStatement()) {
                st.executeUpdate("UPDATE players SET reg_ip = last_ip " +
                    "WHERE reg_ip IS NULL AND last_ip IS NOT NULL");
            }

            try (Statement st = c.createStatement()) {
                st.executeUpdate("CREATE INDEX IF NOT EXISTS idx_players_reg_ip ON players(reg_ip)");
            }
        } catch (SQLException e) {
            plugin.getSLF4JLogger().error("Миграция reg_ip не удалась: {}", e.getMessage(), e);
        }
    }

    private static boolean columnExists(Connection c, String column) throws SQLException {        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(players)")) {
            while (rs.next()) {
                if (column.equalsIgnoreCase(rs.getString("name"))) return true;
            }
        }
        return false;
    }

     
                                                                             
                                                         
     
    public CompletableFuture<Void> pruneLoginHistory(int retentionDays) {
        long cutoff = System.currentTimeMillis() - (long) retentionDays * 86_400_000L;
        return submit(() -> {
            Connection c = conn();
            if (c == null) return null;
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM login_history WHERE timestamp < ?")) {
                ps.setLong(1, cutoff);
                ps.executeUpdate();
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("pruneLoginHistory failed: {}", e.getMessage(), e);
            }
            return null;
        });
    }

    

    public CompletableFuture<Boolean> isRegistered(String nickname) {
        return submit(() -> {
            Connection c = conn();
            if (c == null) return Boolean.FALSE;
            try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM players WHERE name = ?")) {
                ps.setString(1, nickname);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next();
                }
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("isRegistered failed: {}", e.getMessage(), e);
                return Boolean.FALSE;
            }
        });
    }

     
                                                      
      
                                                                         
                                                                        
                          
      
                                                                          
                                                                                 
                                                                            
                                                                        
                                
      
                                                                      
                                                                  
      
                                                                         
                                    
     
    public CompletableFuture<RegisterResult> registerPlayer(String nickname, String hash,
                                                             String ip, int ipLimit) {
        return submit(() -> {
            Connection c = conn();
            if (c == null) return RegisterResult.FAILED;

            if (ipLimit > 0 && ip != null) {
                try {
                    int existing = countByRegistrationIp(c, ip);
                    if (existing >= ipLimit) {
                        plugin.getDebugManager().log("IP_LIMIT_BLOCK",
                                ip + " has " + existing + "/" + ipLimit);
                        return RegisterResult.IP_LIMIT;
                    }
                } catch (SQLException e) {
                    
                    
                    plugin.getSLF4JLogger().error("Проверка лимита IP не удалась: {}", e.getMessage(), e);
                    return RegisterResult.FAILED;
                }
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO players (name, password_hash, registered_at, last_ip, reg_ip) " +
                    "VALUES (?, ?, ?, ?, ?)")) {
                ps.setString(1, nickname);
                ps.setString(2, hash);
                ps.setLong(3, System.currentTimeMillis());
                ps.setString(4, ip);
                ps.setString(5, ip);
                ps.executeUpdate();
                return RegisterResult.SUCCESS;
            } catch (SQLException e) {
                
                if (isConstraintViolation(e)) {
                    plugin.getSLF4JLogger().debug("registerPlayer: {} уже зарегистрирован", nickname);
                    return RegisterResult.NAME_TAKEN;
                }
                plugin.getSLF4JLogger().error("registerPlayer failed: {}", e.getMessage(), e);
                return RegisterResult.FAILED;
            }
        });
    }

                                                                                      
    private int countByRegistrationIp(Connection c, String ip) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM players WHERE reg_ip = ?")) {
            ps.setString(1, ip);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

                                                                            
    public enum RegisterResult {
        SUCCESS,
        NAME_TAKEN,
        IP_LIMIT,
        FAILED
    }

    private static boolean isConstraintViolation(SQLException e) {
        String msg = e.getMessage();
        return msg != null && (msg.contains("UNIQUE constraint failed")
            || msg.contains("PRIMARY KEY constraint failed"));
    }

    public CompletableFuture<PlayerData> getPlayerData(String nickname) {
        return submit(() -> {
            Connection c = conn();
            if (c == null) return null;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT name, password_hash, registered_at, last_ip, total_logins, session_until " +
                    "FROM players WHERE name = ?")) {
                ps.setString(1, nickname);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    PlayerData data = new PlayerData();
                    data.name = rs.getString("name");
                    data.passwordHash = rs.getString("password_hash");
                    data.registeredAt = rs.getLong("registered_at");
                    data.lastIp = rs.getString("last_ip");
                    data.totalLogins = rs.getInt("total_logins");
                    data.sessionUntil = rs.getLong("session_until");
                    return data;
                }
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("getPlayerData failed: {}", e.getMessage(), e);
                return null;
            }
        });
    }

    public CompletableFuture<Void> updatePassword(String nickname, String hash) {
        return submit(() -> {
            exec("UPDATE players SET password_hash = ? WHERE name = ?",
                ps -> {
                    ps.setString(1, hash);
                    ps.setString(2, nickname);
                });
            return null;
        });
    }

    public CompletableFuture<Void> updateSession(String nickname, long until) {
        return submit(() -> {
            exec("UPDATE players SET session_until = ? WHERE name = ?",
                ps -> {
                    ps.setLong(1, until);
                    ps.setString(2, nickname);
                });
            return null;
        });
    }

    public CompletableFuture<Void> updateLastIp(String nickname, String ip) {
        return submit(() -> {
            exec("UPDATE players SET last_ip = ?, total_logins = total_logins + 1 WHERE name = ?",
                ps -> {
                    ps.setString(1, ip);
                    ps.setString(2, nickname);
                });
            return null;
        });
    }

    public CompletableFuture<Void> logLogin(String name, String ip, boolean success) {
        return submit(() -> {
            exec("INSERT INTO login_history (name, ip, success, timestamp) VALUES (?, ?, ?, ?)",
                ps -> {
                    ps.setString(1, name);
                    ps.setString(2, ip);
                    ps.setInt(3, success ? 1 : 0);
                    ps.setLong(4, System.currentTimeMillis());
                });
            return null;
        });
    }

    public CompletableFuture<Integer> getFailedLogins(String name, long since) {
        return submit(() -> {
            Connection c = conn();
            if (c == null) return 0;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM login_history WHERE name = ? AND success = 0 AND timestamp > ?")) {
                ps.setString(1, name);
                ps.setLong(2, since);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("getFailedLogins failed: {}", e.getMessage(), e);
                return 0;
            }
        });
    }

     
                                                     
      
                                                                          
                                                                           
                                
      
                                                                           
                                                                     
     
    public CompletableFuture<Integer> countAccountsByIp(String ip) {
        return submit(() -> {
            Connection c = conn();
            if (c == null) return 0;
            try {
                return countByRegistrationIp(c, ip);
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("countAccountsByIp failed: {}", e.getMessage(), e);
                return 0;
            }
        });
    }

    

    public CompletableFuture<List<String>> getPastNicknames(String ip, String currentNick) {
        return submit(() -> {
            List<String> result = new ArrayList<>();
            Connection c = conn();
            if (c == null) return result;
            try (PreparedStatement ps = c.prepareStatement(S.d(M.SQL_IP_HISTORY_GET))) {
                ps.setString(1, ip);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String nick = rs.getString("nickname");
                        if (!nick.equalsIgnoreCase(currentNick)) result.add(nick);
                    }
                }
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("getPastNicknames failed: {}", e.getMessage(), e);
            }
            return result;
        });
    }

    public CompletableFuture<Void> recordNickname(String nickname, String ip) {
        return submit(() -> {
            long now = System.currentTimeMillis();
            exec(S.d(M.SQL_IP_HISTORY_UPSERT), ps -> {
                ps.setString(1, ip);
                ps.setString(2, nickname);
                ps.setLong(3, now);
                ps.setLong(4, now);
                ps.setLong(5, now);
            });
            return null;
        });
    }

    public CompletableFuture<List<String>> getIpsForNickname(String nickname) {
        return submit(() -> queryStrings(S.d(M.SQL_IP_GET_FOR_NICK), nickname));
    }

    public CompletableFuture<List<String>> getAllNicknamesForIp(String ip) {
        return submit(() -> queryStrings(S.d(M.SQL_IP_GET_ALL_NICKS), ip));
    }

    public CompletableFuture<Long> getLastSeen(String ip, String nickname) {
        return submit(() -> {
            Connection c = conn();
            if (c == null) return 0L;
            try (PreparedStatement ps = c.prepareStatement(S.d(M.SQL_IP_GET_LAST_SEEN))) {
                ps.setString(1, ip);
                ps.setString(2, nickname);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getLong(1) : 0L;
                }
            } catch (SQLException e) {
                plugin.getSLF4JLogger().error("getLastSeen failed: {}", e.getMessage(), e);
                return 0L;
            }
        });
    }

    

    private List<String> queryStrings(String sql, String arg) {
        List<String> result = new ArrayList<>();
        Connection c = conn();
        if (c == null) return result;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, arg);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(rs.getString(1));
            }
        } catch (SQLException e) {
            plugin.getSLF4JLogger().error("queryStrings failed: {}", e.getMessage(), e);
        }
        return result;
    }

    private void exec(String sql, StatementBinder binder) {
        Connection c = conn();
        if (c == null) return;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            ps.executeUpdate();
        } catch (SQLException e) {
            plugin.getSLF4JLogger().error("SQL failed [{}]: {}", sql, e.getMessage(), e);
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    public static class PlayerData {
        public String name;
        public String passwordHash;
        public long registeredAt;
        public String lastIp;
        public int totalLogins;
        public long sessionUntil;
    }
}