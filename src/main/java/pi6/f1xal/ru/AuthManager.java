package pi6.f1xal.ru;

import at.favre.lib.crypto.bcrypt.BCrypt;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

 
                             
  
                                                                    
                                                                         
                                                                
                                         
                                                      
 
public class AuthManager {

    private final PiAuth plugin;
    private final DatabaseManager db;

                                                                         
    private final java.util.Map<UUID, Boolean> authenticatedPlayers = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.Map<UUID, Long> lastAttemptTimes = new java.util.concurrent.ConcurrentHashMap<>();

    public AuthManager(PiAuth plugin, DatabaseManager db) {
        this.plugin = plugin;
        this.db = db;
    }

    public DatabaseManager getDatabase() {
        return db;
    }

    private JavaPlugin plugin() {
        return plugin;
    }

    public CompletableFuture<Boolean> isRegistered(String nickname) {
        plugin.getDebugManager().log("CHECK_REGISTERED", nickname);
        return db.isRegistered(nickname);
    }

     
                                                                      
                           
     
    public boolean validatePassword(String password, Player player) {
        plugin.getDebugManager().log("VALIDATE_PASS", player.getName());
        if (password == null) {
            player.sendMessage(color("messages.invalid-chars"));
            return false;
        }

        
        int configuredMin = plugin.getConfig().getInt("settings.min-password-length", 4);
        int configuredMax = plugin.getConfig().getInt("settings.max-password-length", 32);
        int min = configuredMin;
        int max = configuredMax;
        if (max <= 0) max = 32;
        if (min <= 0) min = 4;
        if (min > max) min = max;

        if (password.length() < min) {
            player.sendMessage(color("messages.password-too-short")
                .replace("%min%", String.valueOf(min)));
            return false;
        }
        if (password.length() > max) {
            player.sendMessage(color("messages.password-too-long")
                .replace("%max%", String.valueOf(max)));
            return false;
        }

        if (!password.matches("[A-Za-z0-9_!@#$%^&*\\-+=.,?]+")) {
            player.sendMessage(color("messages.invalid-chars"));
            return false;
        }
        return true;
    }

    public boolean checkCooldown(Player player) {
        int cooldownSec = plugin.getConfig().getInt("settings.attempt-cooldown-seconds", 5);
        UUID uuid = player.getUniqueId();
        Long lastTime = lastAttemptTimes.get(uuid);
        if (lastTime != null) {
            long elapsed = (System.currentTimeMillis() - lastTime) / 1000;
            if (elapsed < cooldownSec) {
                player.sendMessage(color("messages.cooldown")
                    .replace("%seconds%", String.valueOf(cooldownSec - elapsed)));
                return false;
            }
        }
        lastAttemptTimes.put(uuid, System.currentTimeMillis());
        return true;
    }

    public CompletableFuture<DatabaseManager.RegisterResult> registerPlayer(String nickname,
                                                                            String password,
                                                                            String ip) {
        plugin.getDebugManager().log("REGISTER", nickname + " from " + ip);
        int ipLimit = plugin.getConfig().getInt("settings.max-accounts-per-ip", 2);

        
        
        return CompletableFuture.supplyAsync(() ->
                BCrypt.withDefaults().hashToString(12, password.toCharArray()))
            .thenCompose(hash -> db.registerPlayer(nickname, hash, ip, ipLimit))
            .thenApply(result -> {
                if (result == DatabaseManager.RegisterResult.SUCCESS) {
                    plugin.getPiLogger().logRegister(nickname, ip);
                }
                return result;
            });
    }

     
                                                                      
                                         
     
    public CompletableFuture<Boolean> checkPassword(String nickname, String password) {
        plugin.getDebugManager().log("CHECK_PASSWORD", nickname);
        if (password == null) return CompletableFuture.completedFuture(Boolean.FALSE);

        return db.getPlayerData(nickname).thenApplyAsync(data -> {
            if (data == null || data.passwordHash == null) return Boolean.FALSE;
            try {
                BCrypt.Result result = BCrypt.verifyer().verify(
                    password.toCharArray(), data.passwordHash);
                return result.verified;
            } catch (Exception e) {
                
                
                plugin.getDebugManager().log("CHECK_PASSWORD_ERROR", nickname);
                return Boolean.FALSE;
            }
        });
    }

    public void setAuthenticated(Player player, boolean authenticated) {
        plugin.getDebugManager().log("SET_AUTH", player.getName() + " = " + authenticated);
        if (authenticated) {
            authenticatedPlayers.put(player.getUniqueId(), Boolean.TRUE);
            try {
                plugin.getTwinkDetector().checkAndNotify(player, getIp(player));
            } catch (Throwable t) {
                plugin.getSLF4JLogger().warn("TwinkDetector failed: {}", t.getMessage(), t);
            }
        } else {
            authenticatedPlayers.remove(player.getUniqueId());
        }
    }

    public boolean isAuthenticated(Player player) {
        return Boolean.TRUE.equals(authenticatedPlayers.get(player.getUniqueId()));
    }

    public void logLoginAttempt(Player player, String ip, boolean success) {
        plugin.getDebugManager().log("LOGIN_ATTEMPT", player.getName() + " success=" + success);
        db.logLogin(player.getName(), ip, success);
        plugin.getPiLogger().logLogin(player.getName(), ip, success);
    }

    public CompletableFuture<Integer> getRecentFailedAttempts(Player player) {
        long since = System.currentTimeMillis() - 600_000L;
        return db.getFailedLogins(player.getName(), since);
    }

    public CompletableFuture<Boolean> canLogin(Player player) {
        int max = plugin.getConfig().getInt("settings.max-login-attempts", 3);
        return getRecentFailedAttempts(player).thenApply(failed -> failed < max);
    }

    public void updateSession(Player player, String ip) {
        plugin.getDebugManager().log("UPDATE_SESSION", player.getName());
        int minutes = plugin.getConfig().getInt("settings.session-duration-minutes", 30);
        long until = System.currentTimeMillis() + (long) minutes * 60_000L;
        db.updateSession(player.getName(), until);
        db.updateLastIp(player.getName(), ip);
    }

     
                                                                         
                                                                            
     
    public void invalidateSession(String nickname) {
        plugin.getDebugManager().log("INVALIDATE_SESSION", nickname);
        db.updateSession(nickname, 0L);
    }

    public CompletableFuture<Boolean> hasValidSession(Player player, String ip) {
        return db.getPlayerData(player.getName()).thenApply(data -> {
            if (data == null) return Boolean.FALSE;
            if (!ip.equals(data.lastIp)) return Boolean.FALSE;
            return System.currentTimeMillis() < data.sessionUntil;
        });
    }

    public CompletableFuture<Void> changePassword(String nickname, String newPassword) {
        plugin.getDebugManager().log("CHANGE_PASSWORD", nickname);
        return CompletableFuture.supplyAsync(() ->
                BCrypt.withDefaults().hashToString(12, newPassword.toCharArray()))
            .thenCompose(hash -> db.updatePassword(nickname, hash));
    }

    public void removePlayer(Player player) {
        plugin.getDebugManager().log("REMOVE_PLAYER", player.getName());
        UUID uuid = player.getUniqueId();
        authenticatedPlayers.remove(uuid);
        lastAttemptTimes.remove(uuid);
    }

    public CompletableFuture<DatabaseManager.PlayerData> getPlayerData(String nickname) {
        return db.getPlayerData(nickname);
    }

    public String getIp(Player player) {
        return player.getAddress().getAddress().getHostAddress();
    }

    private String color(String path) {
        String text = plugin.getConfig().getString(path, "");
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', text);
    }
}