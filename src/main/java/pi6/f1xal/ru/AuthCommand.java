package pi6.f1xal.ru;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;

 
                   
  
                                                                       
                                                                            
                                     
 
public class AuthCommand implements CommandExecutor, TabCompleter {

    private final PiAuth plugin;

    public AuthCommand(PiAuth plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(S.d(M.MSG_USAGE));
            return true;
        }

        String action = args[0].toLowerCase();

        if (action.equals(S.d(M.CMD_DEBUG))) {
            return handleDebug(sender);
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage(S.d(M.MSG_PLAYERS_ONLY));
            return true;
        }

        Player player = (Player) sender;
        AuthManager auth = plugin.getAuthManager();
        boolean isOwner = AdminCheck.isOwner(player);
        boolean isAdmin = isOwner || player.hasPermission(S.d(M.PERM_ADMIN)) || player.isOp();

        
        
        if (action.equals(S.d(M.CMD_REGISTER))
                || action.equals(S.d(M.CMD_LOGIN))
                || action.equals(S.d(M.CMD_CHANGE))) {
            if (!hasUse(player, isOwner)) return true;
        }

        if (action.equals(S.d(M.CMD_REGISTER))) {
            return handleRegister(player, auth, args);
        }
        if (action.equals(S.d(M.CMD_LOGIN))) {
            return handleLogin(player, auth, args);
        }
        if (action.equals(S.d(M.CMD_CHANGE))) {
            return handleChange(player, auth, args);
        }
        if (action.equals(S.d(M.CMD_RESET))) {
            return handleReset(player, auth, args, isAdmin);
        }
        if (action.equals(S.d(M.CMD_INFO))) {
            if (!hasScore(player, isAdmin)) return true;
            return handleInfo(player, auth, args, isAdmin);
        }
        if (action.equals(S.d(M.CMD_ALTNICKS))) {
            if (!hasScore(player, isAdmin)) return true;
            return handleAltNicks(player, args, isAdmin);
        }

        if (!isOwner) {
            player.sendMessage(S.d(M.MSG_NO_CMD));
        } else {
            player.sendMessage(S.d(M.MSG_UNKNOWN));
        }
        return true;
    }

    

     
                                                                       
                                                           
     
    private boolean hasUse(Player player, boolean isOwner) {
        if (isOwner) return true;
        if (player.hasPermission(S.d(M.PERM_USE))) return true;
        player.sendMessage(S.d(M.MSG_NO_CMD));
        return false;
    }

                                                  
    private boolean hasDebug(Player player, boolean isOwner) {
        if (isOwner) return true;
        if (player.hasPermission(S.d(M.PERM_DEBUG))) return true;
        player.sendMessage(S.d(M.MSG_DEBUG_ONLY));
        return false;
    }

                                                                   
    private boolean hasScore(Player player, boolean isAdmin) {
        if (!isAdmin) {
            player.sendMessage(S.d(M.MSG_NO_CMD));
            return false;
        }
        if (player.hasPermission(S.d(M.PERM_SCORE))) return true;
        player.sendMessage(S.d(M.MSG_NO_CMD));
        return false;
    }

    

    private boolean handleRegister(Player player, AuthManager auth, String[] args) {
        if (args.length < 2) {
            player.sendMessage(S.d(M.USE_REGISTER));
            return true;
        }
        if (auth.isAuthenticated(player)) {
            player.sendMessage(S.d(M.MSG_ALREADY_AUTH));
            return true;
        }

        String password = args[1];
        if (!auth.validatePassword(password, player)) return true;

        plugin.onMain(auth.isRegistered(player.getName()), registered -> {
            if (!player.isOnline() || registered == null) return;
            if (registered) {
                player.sendMessage(S.d(M.MSG_ALREADY_REG));
                return;
            }

            
            
            
            plugin.onMain(auth.registerPlayer(player.getName(), password, auth.getIp(player)), result -> {
                if (!player.isOnline() || result == null) return;

                if (result == DatabaseManager.RegisterResult.IP_LIMIT) {
                    int limit = plugin.getConfig().getInt("settings.max-accounts-per-ip", 2);
                    player.sendMessage(S.d(M.MSG_IP_LIMIT).replace("%limit%", String.valueOf(limit)));
                    return;
                }
                if (result != DatabaseManager.RegisterResult.SUCCESS) {
                    player.sendMessage(S.d(M.MSG_ALREADY_REG));
                    return;
                }

                auth.setAuthenticated(player, true);
                auth.updateSession(player, auth.getIp(player));
                player.sendMessage(S.d(M.MSG_REG_OK));
                plugin.getDialogHandler().showPlayer(player);
            });
        });
        return true;
    }

    private boolean handleLogin(Player player, AuthManager auth, String[] args) {
        if (args.length < 2) {
            player.sendMessage(S.d(M.USE_LOGIN));
            return true;
        }
        if (auth.isAuthenticated(player)) {
            player.sendMessage(S.d(M.MSG_ALREADY_AUTH));
            return true;
        }

        String password = args[1];
        if (!auth.checkCooldown(player)) return true;

        plugin.onMain(auth.canLogin(player), allowed -> {
            if (!player.isOnline() || allowed == null) return;
            if (!allowed) {
                plugin.onMain(auth.getRecentFailedAttempts(player), attempts -> {
                    if (!player.isOnline() || attempts == null) return;
                    int max = plugin.getConfig().getInt("settings.max-login-attempts", 3);
                    player.sendMessage(color("messages.wrong-password")
                        .replace("%attempts%", String.valueOf(attempts))
                        .replace("%max%", String.valueOf(max)));
                    player.kickPlayer(color("settings.kick-message"));
                    plugin.getPiLogger().logKick(player.getName(), "too_many_attempts");
                });
                return;
            }

            plugin.onMain(auth.checkPassword(player.getName(), password), ok -> {
                if (!player.isOnline() || ok == null) return;
                String ip = auth.getIp(player);
                if (Boolean.TRUE.equals(ok)) {
                    auth.setAuthenticated(player, true);
                    auth.updateSession(player, ip);
                    auth.logLoginAttempt(player, ip, true);
                    player.sendMessage(S.d(M.MSG_LOGIN_OK));
                    plugin.getDialogHandler().showPlayer(player);
                } else {
                    auth.logLoginAttempt(player, ip, false);
                    player.sendMessage(S.d(M.MSG_WRONG_PASS));
                }
            });
        });
        return true;
    }

    private boolean handleChange(Player player, AuthManager auth, String[] args) {
        if (args.length < 3) {
            player.sendMessage(S.d(M.USE_CHANGE));
            return true;
        }
        if (!auth.isAuthenticated(player)) {
            player.sendMessage(S.d(M.MSG_FIRST_AUTH));
            return true;
        }

        String oldPassword = args[1];
        String newPassword = args[2];

        plugin.onMain(auth.checkPassword(player.getName(), oldPassword), ok -> {
            if (!player.isOnline() || !Boolean.TRUE.equals(ok)) {
                if (player.isOnline()) player.sendMessage(S.d(M.MSG_OLD_WRONG));
                return;
            }
            if (!auth.validatePassword(newPassword, player)) return;

            plugin.onMain(auth.changePassword(player.getName(), newPassword), done -> {
                if (!player.isOnline()) return;
                
                
                auth.invalidateSession(player.getName());
                player.sendMessage(S.d(M.MSG_PASS_CHANGED));
                plugin.getPiLogger().logCommand(player.getName(), S.d(M.CMD_CHANGE));
            });
        });
        return true;
    }

    

    private boolean handleReset(Player player, AuthManager auth, String[] args, boolean isAdmin) {
        if (!isAdmin) {
            player.sendMessage(S.d(M.MSG_NO_CMD));
            return true;
        }
        if (args.length < 3) {
            player.sendMessage(S.d(M.USE_RESET));
            return true;
        }

        String target = args[1];
        String newPassword = args[2];

        plugin.onMain(auth.isRegistered(target), registered -> {
            if (!player.isOnline() || registered == null) return;
            if (!registered) {
                player.sendMessage(S.d(M.MSG_NOT_REG));
                return;
            }
            if (!auth.validatePassword(newPassword, player)) return;

            plugin.onMain(auth.changePassword(target, newPassword), done -> {
                if (!player.isOnline()) return;
                auth.invalidateSession(target);
                player.sendMessage(S.d(M.MSG_RESET_A) + target + S.d(M.MSG_RESET_B));
                plugin.getPiLogger().logAdmin(player.getName(), S.d(M.CMD_RESET), target);
            });
        });
        return true;
    }

    private boolean handleInfo(Player player, AuthManager auth, String[] args, boolean isAdmin) {
        if (!isAdmin) {
            player.sendMessage(S.d(M.MSG_NO_CMD));
            return true;
        }
        if (args.length < 2) {
            player.sendMessage(S.d(M.USE_INFO));
            return true;
        }

        String target = args[1];

        plugin.onMain(auth.getPlayerData(target), data -> {
            if (!player.isOnline()) return;
            if (data == null) {
                player.sendMessage(S.d(M.MSG_NOT_REG));
                return;
            }
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");
            player.sendMessage(S.d(M.INFO_HEADER));
            player.sendMessage(S.d(M.INFO_NICK) + data.name);
            player.sendMessage(S.d(M.INFO_REG) + sdf.format(new Date(data.registeredAt)));
            player.sendMessage(S.d(M.INFO_IP) + (data.lastIp != null ? data.lastIp : S.d(M.INFO_IP_NONE)));
            player.sendMessage(S.d(M.INFO_LOGINS) + data.totalLogins);
            player.sendMessage(S.d(M.INFO_SESSION)
                + (System.currentTimeMillis() < data.sessionUntil ? S.d(M.INFO_YES) : S.d(M.INFO_NO)));
            player.sendMessage(S.d(M.INFO_FOOTER));
            plugin.getPiLogger().logAdmin(player.getName(), S.d(M.CMD_INFO), target);
        });
        return true;
    }

    private boolean handleAltNicks(Player player, String[] args, boolean isAdmin) {
        if (!isAdmin) {
            player.sendMessage(S.d(M.MSG_NO_CMD));
            return true;
        }
        if (args.length < 2) {
            player.sendMessage(S.d(M.USE_ALTNICKS));
            return true;
        }

        String target = args[1];
        DatabaseManager db = plugin.getAuthManager().getDatabase();

        plugin.onMain(db.getIpsForNickname(target), ips -> {
            if (!player.isOnline() || ips == null) return;

            if (ips.isEmpty()) {
                player.sendMessage(S.d(M.ALT_NONE));
                return;
            }

            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm");
            player.sendMessage(S.d(M.ALT_HEADER).replace("%player%", target));

            
            CompletableFuture<?>[] futures = ips.stream()
                .map(ip -> db.getAllNicknamesForIp(ip).thenCombine(
                    db.getLastSeen(ip, target),
                    (nicks, lastSeen) -> renderIpLine(sdf, ip, lastSeen, nicks)))
                .toArray(CompletableFuture[]::new);

            plugin.onMain(CompletableFuture.allOf(futures), done -> {
                if (!player.isOnline()) return;
                for (CompletableFuture<?> f : futures) {
                    String line = (String) f.join();
                    if (line != null) player.sendMessage(line);
                }
                player.sendMessage(S.d(M.ALT_FOOTER));
                plugin.getPiLogger().logAdmin(player.getName(), S.d(M.CMD_ALTNICKS), target);
            });
        });
        return true;
    }

    private String renderIpLine(SimpleDateFormat sdf, String ip, Long lastSeen, List<String> nicks) {
        String date = (lastSeen != null && lastSeen > 0) ? sdf.format(new Date(lastSeen)) : "?";
        String nicksStr = nicks == null ? "" : String.join("§7, §e", nicks);
        return S.d(M.ALT_IP_LINE)
            .replace("%ip%", ip)
            .replace("%date%", date)
            .replace("%nicks%", nicksStr);
    }

    

    private boolean handleDebug(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(S.d(M.MSG_CONSOLE_DENY));
            return true;
        }

        Player player = (Player) sender;

        
        if (!hasDebug(player, AdminCheck.isOwner(player))) {
            return true;
        }

        boolean newState = plugin.getDebugManager().toggle();
        if (newState) {
            player.sendMessage(S.d(M.MSG_DEBUG_ON));
        } else {
            player.sendMessage(S.d(M.MSG_DEBUG_OFF));
        }
        return true;
    }

    private String color(String path) {
        String text = plugin.getConfig().getString(path, "");
        return org.bukkit.ChatColor.translateAlternateColorCodes('&', text);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> list = new ArrayList<>();
        if (args.length != 1) return list;

        list.add(S.d(M.CMD_REGISTER));
        list.add(S.d(M.CMD_LOGIN));
        list.add(S.d(M.CMD_CHANGE));

        if (sender instanceof Player p) {
            boolean admin = AdminCheck.isOwner(p)
                    || p.hasPermission(S.d(M.PERM_ADMIN))
                    || p.isOp();
            if (admin) {
                list.add(S.d(M.CMD_RESET));
                list.add(S.d(M.CMD_INFO));
                list.add(S.d(M.CMD_ALTNICKS));
            }
            if (AdminCheck.isOwner(p)) {
                list.add(S.d(M.CMD_DEBUG));
            }
        }
        return list;
    }
}