package pi6.f1xal.ru;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import java.lang.reflect.Field;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public class PiAuth extends JavaPlugin {

    private DatabaseManager databaseManager;
    private AuthManager authManager;
    private PiLogger piLogger;
    private DialogHandler dialogHandler;
    private TwinkDetector twinkDetector;
    private DebugManager debugManager;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();

        this.databaseManager = new DatabaseManager(this);
        this.databaseManager.connect();

        this.piLogger = new PiLogger(this);
        this.debugManager = new DebugManager(this);
        this.authManager = new AuthManager(this, databaseManager);
        this.dialogHandler = new DialogHandler(this);
        this.twinkDetector = new TwinkDetector(this);

        getServer().getPluginManager().registerEvents(new AuthListener(this), this);
        getServer().getPluginManager().registerEvents(dialogHandler, this);

        registerCommands();
        scheduleMaintenance();

        pi6.f1xal.lib.Startup.printManaged(this, "PiAuth", new String[]{});
    }

     
                                                                     
                                                                    
     
    private void scheduleMaintenance() {
        int retentionDays = Math.max(1, getConfig().getInt("settings.login-history-retention-days", 30));
        long periodTicks = 20L * 60 * 60 * 24;

        getServer().getScheduler().runTaskTimerAsynchronously(this,
            () -> databaseManager.pruneLoginHistory(retentionDays), periodTicks, periodTicks);
    }

     
                                                                             
     
    public <T> void onMain(CompletableFuture<T> future, Consumer<T> action) {
        future.handle((value, error) -> {
            if (error != null) {
                getSLF4JLogger().error("Async task failed: {}", error.getMessage(), error);
            }
            return value;
        }).thenAccept(value -> {
            if (!isEnabled()) return;
            getServer().getScheduler().runTask(this, () -> action.accept(value));
        });
    }

    private void registerCommands() {
        try {
            Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            CommandMap commandMap = (CommandMap) commandMapField.get(Bukkit.getServer());

            Command cmd = commandMap.getCommand("piauth");
            if (cmd instanceof PluginCommand) {
                PluginCommand pluginCmd = (PluginCommand) cmd;
                AuthCommand executor = new AuthCommand(this);
                pluginCmd.setExecutor(executor);
                pluginCmd.setTabCompleter(executor);
                getLogger().info("Command /piauth registered successfully");
            }
        } catch (Exception e) {
            getLogger().severe("Failed to register command: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void onDisable() {
        if (databaseManager != null) {
            databaseManager.disconnect();
        }
        pi6.f1xal.lib.Startup.printDisable("PiAuth");
    }

    public void showLoginDialog(Player player) {
        dialogHandler.showLoginDialog(player);
    }

    public void showRegisterDialog(Player player) {
        dialogHandler.showRegisterDialog(player);
    }

    public AuthManager getAuthManager() {
        return authManager;
    }

    public DialogHandler getDialogHandler() {
        return dialogHandler;
    }

    public PiLogger getPiLogger() {
        return piLogger;
    }

    public TwinkDetector getTwinkDetector() {
        return twinkDetector;
    }

    public DatabaseManager getDatabase() {
        return databaseManager;
    }

    public DebugManager getDebugManager() {
        return debugManager;
    }
}