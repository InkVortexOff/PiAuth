package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

 
                                                    
  
                                                                           
                                                                          
                                          
 
public class DialogHandler implements Listener {

    private final PiAuth plugin;
    private final Map<UUID, AuthDialogType> playerDialogTypes = new ConcurrentHashMap<>();
    private final Map<UUID, Long> loginTimers = new ConcurrentHashMap<>();

    private static final Key LOGIN_ACTION_KEY = Key.key("piauth:login");
    private static final Key REGISTER_ACTION_KEY = Key.key("piauth:register");
    private static final Key CANCEL_ACTION_KEY = Key.key("piauth:cancel");

    public enum AuthDialogType { LOGIN, REGISTER }

    public DialogHandler(PiAuth plugin) {
        this.plugin = plugin;
    }

    public void showLoginDialog(Player player) {
        playerDialogTypes.put(player.getUniqueId(), AuthDialogType.LOGIN);
        startLoginTimer(player);

        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(Component.text(color("&6&lВход на сервер")))
                .canCloseWithEscape(false)
                .body(List.of(DialogBody.plainMessage(
                    Component.text("Введите ваш пароль для входа", NamedTextColor.GRAY))))
                .inputs(List.of(
                    DialogInput.text("password", Component.text("Пароль", NamedTextColor.GREEN))
                        .initial("").maxLength(32).build()
                )).build())
            .type(DialogType.confirmation(
                ActionButton.create(Component.text("Войти", NamedTextColor.GREEN),
                    Component.text("Нажмите для входа"), 100,
                    DialogAction.customClick(LOGIN_ACTION_KEY, null)),
                ActionButton.create(Component.text("Отмена", NamedTextColor.RED),
                    Component.text("Закрыть окно"), 100,
                    DialogAction.customClick(CANCEL_ACTION_KEY, null))
            )));
        player.showDialog(dialog);
    }

    public void showRegisterDialog(Player player) {
        playerDialogTypes.put(player.getUniqueId(), AuthDialogType.REGISTER);
        startLoginTimer(player);

        Dialog dialog = Dialog.create(builder -> builder.empty()
            .base(DialogBase.builder(Component.text(color("&6&lРегистрация")))
                .canCloseWithEscape(false)
                .body(List.of(DialogBody.plainMessage(
                    Component.text("Придумайте пароль (буквы, цифры, _)", NamedTextColor.GRAY))))
                .inputs(List.of(
                    DialogInput.text("password", Component.text("Пароль", NamedTextColor.GREEN))
                        .initial("").maxLength(32).build(),
                    DialogInput.text("password_confirm",
                        Component.text("Повторите пароль", NamedTextColor.GREEN))
                        .initial("").maxLength(32).build()
                )).build())
            .type(DialogType.confirmation(
                ActionButton.create(Component.text("Зарегистрироваться", NamedTextColor.GREEN),
                    Component.text("Подтвердить"), 100,
                    DialogAction.customClick(REGISTER_ACTION_KEY, null)),
                ActionButton.create(Component.text("Отмена", NamedTextColor.RED),
                    Component.text("Закрыть окно"), 100,
                    DialogAction.customClick(CANCEL_ACTION_KEY, null))
            )));
        player.showDialog(dialog);
    }

     
                                                                                
                                                                         
                                                                             
                             
     
    private void startLoginTimer(Player player) {
        UUID uuid = player.getUniqueId();
        if (loginTimers.containsKey(uuid)) return;

        int seconds = plugin.getConfig().getInt("settings.login-timeout-seconds", 60);
        long endTime = System.currentTimeMillis() + seconds * 1000L;
        loginTimers.put(uuid, endTime);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (plugin.getAuthManager().isAuthenticated(player)) return;
            Long deadline = loginTimers.get(uuid);
            if (deadline != null && deadline <= endTime) {
                player.kickPlayer(color("messages.timeout"));
                plugin.getPiLogger().logKick(player.getName(), "timeout");
            }
        }, seconds * 20L);
    }

    @EventHandler
    public void onDialogClick(PlayerCustomClickEvent event) {
        if (!(event.getCommonConnection() instanceof io.papermc.paper.connection.PlayerGameConnection connection)) return;
        Player player = connection.getPlayer();
        Key actionKey = event.getIdentifier();

        if (actionKey.equals(CANCEL_ACTION_KEY)) {
            handleCancel(player);
            return;
        }

        DialogResponseView view = event.getDialogResponseView();
        if (view == null) return;

        String password = view.getText("password");
        if (password == null || password.isEmpty()) {
            int max = plugin.getConfig().getInt("settings.max-login-attempts", 3);
            player.sendMessage(color("messages.wrong-password")
                .replace("%attempts%", "0").replace("%max%", String.valueOf(max)));
            reopenDialog(player);
            return;
        }

        if (actionKey.equals(REGISTER_ACTION_KEY)) {
            String confirm = view.getText("password_confirm");
            if (!password.equals(confirm)) {
                player.sendMessage(color("messages.password-mismatch"));
                reopenDialog(player);
                return;
            }
            handleRegister(player, password);
        } else if (actionKey.equals(LOGIN_ACTION_KEY)) {
            handleLogin(player, password);
        }
    }

    private void handleLogin(Player player, String password) {
        AuthManager auth = plugin.getAuthManager();
        if (!auth.validatePassword(password, player)) { reopenDialog(player); return; }
        if (!auth.checkCooldown(player)) { reopenDialog(player); return; }

        String ip = auth.getIp(player);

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
                    playerDialogTypes.remove(player.getUniqueId());
                    loginTimers.remove(player.getUniqueId());
                });
                return;
            }

            plugin.onMain(auth.checkPassword(player.getName(), password), ok -> {
                if (!player.isOnline() || ok == null) return;
                if (Boolean.TRUE.equals(ok)) {
                    auth.setAuthenticated(player, true);
                    auth.updateSession(player, ip);
                    auth.logLoginAttempt(player, ip, true);
                    player.sendMessage(color("messages.login-success"));
                    player.closeInventory();
                    showPlayer(player);
                    plugin.getPiLogger().logLogin(player.getName(), ip, true);
                    playerDialogTypes.remove(player.getUniqueId());
                    loginTimers.remove(player.getUniqueId());
                } else {
                    auth.logLoginAttempt(player, ip, false);
                    plugin.onMain(auth.getRecentFailedAttempts(player), attempts -> {
                        if (!player.isOnline() || attempts == null) return;
                        int max = plugin.getConfig().getInt("settings.max-login-attempts", 3);
                        player.sendMessage(color("messages.wrong-password")
                            .replace("%attempts%", String.valueOf(attempts))
                            .replace("%max%", String.valueOf(max)));

                        if (attempts >= max) {
                            player.kickPlayer(color("settings.kick-message"));
                            plugin.getPiLogger().logKick(player.getName(), "too_many_attempts");
                            playerDialogTypes.remove(player.getUniqueId());
                            loginTimers.remove(player.getUniqueId());
                        } else {
                            reopenDialog(player);
                        }
                    });
                }
            });
        });
    }

    private void handleRegister(Player player, String password) {
        AuthManager auth = plugin.getAuthManager();
        if (!auth.validatePassword(password, player)) { reopenDialog(player); return; }
        if (!auth.checkCooldown(player)) { reopenDialog(player); return; }

        String ip = auth.getIp(player);

        plugin.onMain(auth.isRegistered(player.getName()), registered -> {
            if (!player.isOnline() || registered == null) return;
            if (registered) {
                player.sendMessage(color("messages.already-registered"));
                return;
            }

            
            
            
            plugin.onMain(auth.registerPlayer(player.getName(), password, ip), result -> {
                if (!player.isOnline() || result == null) return;

                if (result == DatabaseManager.RegisterResult.IP_LIMIT) {
                    int limit = plugin.getConfig().getInt("settings.max-accounts-per-ip", 2);
                    player.sendMessage(S.d(M.MSG_IP_LIMIT).replace("%limit%", String.valueOf(limit)));
                    reopenDialog(player);
                    return;
                }
                if (result != DatabaseManager.RegisterResult.SUCCESS) {
                    player.sendMessage(color("messages.already-registered"));
                    reopenDialog(player);
                    return;
                }

                auth.setAuthenticated(player, true);
                auth.updateSession(player, ip);
                player.sendMessage(color("messages.register-success"));
                player.closeInventory();
                showPlayer(player);
                playerDialogTypes.remove(player.getUniqueId());
                loginTimers.remove(player.getUniqueId());
            });
        });
    }

    private void handleCancel(Player player) {
        if (!plugin.getAuthManager().isAuthenticated(player)) {
            player.kickPlayer("§c§l[PiAuth] §7Авторизация обязательна!");
        }
        playerDialogTypes.remove(player.getUniqueId());
        loginTimers.remove(player.getUniqueId());
    }

    private void reopenDialog(Player player) {
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            if (plugin.getAuthManager().isAuthenticated(player)) return;
            AuthDialogType type = playerDialogTypes.get(player.getUniqueId());
            if (type == AuthDialogType.LOGIN) showLoginDialog(player);
            else showRegisterDialog(player);
        }, 5L);
    }

    public void showPlayer(Player player) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showPlayer(plugin, player);
        }
    }

    public void hidePlayer(Player player) {
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.hidePlayer(plugin, player);
        }
    }

    public void removePlayer(UUID uuid) {
        playerDialogTypes.remove(uuid);
        loginTimers.remove(uuid);
    }

    public String color(String path) {
        String text = plugin.getConfig().getString(path, path);
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}