package pi6.f1xal.ru;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import java.lang.reflect.Method;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class LoginScreenHandler implements Listener {

    private final PiAuth plugin;
    private final Map<UUID, Boolean> waitingForLogin;
    private final Map<UUID, Long> lastPacketTime;
    
    private Class<?> packetClass;
    private Constructor<?> packetConstructor;
    private Method sendPacketMethod;
    private Field playerConnectionField;
    private Method getHandleMethod;
    private Class<?> resourceLocationClass;
    private Method rlCreationMethod;
    private boolean reflectionFailed;

    public LoginScreenHandler(PiAuth plugin) {
        this.plugin = plugin;
        this.waitingForLogin = new HashMap<>();
        this.lastPacketTime = new HashMap<>();
        this.reflectionFailed = false;
        initializeReflection();
    }

    private void initializeReflection() {
        try {
            String craftPlayerPath = detectCraftPlayerPath();
            Class<?> craftPlayerClass = Class.forName(craftPlayerPath);
            getHandleMethod = craftPlayerClass.getMethod("getHandle");
            
            Class<?> serverPlayerClass = Class.forName("net.minecraft.server.level.ServerPlayer");
            
            playerConnectionField = findPlayerConnectionField(serverPlayerClass);
            if (playerConnectionField == null) {
                playerConnectionField = serverPlayerClass.getDeclaredField("connection");
            }
            playerConnectionField.setAccessible(true);
            
            Class<?> packetListenerClass = playerConnectionField.getType();
            
            for (Method method : packetListenerClass.getMethods()) {
                Class<?>[] paramTypes = method.getParameterTypes();
                if (paramTypes.length == 1 && paramTypes[0].getSimpleName().contains("Packet")) {
                    sendPacketMethod = method;
                    break;
                }
            }
            
            if (sendPacketMethod == null) {
                for (Method method : packetListenerClass.getDeclaredMethods()) {
                    Class<?>[] paramTypes = method.getParameterTypes();
                    if (paramTypes.length == 1 && paramTypes[0].getSimpleName().contains("Packet")) {
                        method.setAccessible(true);
                        sendPacketMethod = method;
                        break;
                    }
                }
            }
            
            try {
                packetClass = Class.forName("net.minecraft.network.protocol.login.ClientboundLoginCustomQueryPacket");
            } catch (ClassNotFoundException e) {
                try {
                    packetClass = Class.forName("net.minecraft.network.protocol.login.ClientboundLoginPluginRequestPacket");
                } catch (ClassNotFoundException e2) {
                    packetClass = Class.forName("net.minecraft.network.protocol.login.ClientboundCustomQueryPacket");
                }
            }
            
            initializeResourceLocation();
            
            Constructor<?>[] constructors = packetClass.getConstructors();
            for (Constructor<?> constructor : constructors) {
                Class<?>[] paramTypes = constructor.getParameterTypes();
                if (paramTypes.length >= 2) {
                    packetConstructor = constructor;
                    break;
                }
            }
            
            if (packetConstructor == null || sendPacketMethod == null || playerConnectionField == null || rlCreationMethod == null) {
                reflectionFailed = true;
                plugin.getLogger().warning("Reflection initialization incomplete, using fallback");
            } else {
                plugin.getLogger().info("Login Plugin Messages API initialized successfully for Paper 1.21.11");
            }
            
        } catch (Exception e) {
            reflectionFailed = true;
            plugin.getLogger().warning("Reflection failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void initializeResourceLocation() {
        try {
            resourceLocationClass = Class.forName("net.minecraft.resources.ResourceLocation");
            
            Method[] methods = resourceLocationClass.getMethods();
            
            for (Method method : methods) {
                String name = method.getName();
                Class<?>[] params = method.getParameterTypes();
                
                if ((name.equals("fromNamespaceAndPath") || name.equals("of") || name.equals("tryParse")) 
                    && params.length == 2 
                    && params[0] == String.class 
                    && params[1] == String.class) {
                    rlCreationMethod = method;
                    rlCreationMethod.setAccessible(true);
                    plugin.getLogger().info("Found ResourceLocation creation method: " + name);
                    return;
                }
            }
            
            for (Method method : methods) {
                String name = method.getName();
                Class<?>[] params = method.getParameterTypes();
                
                if (name.equals("parse") || name.equals("tryParse") && params.length == 1 && params[0] == String.class) {
                    rlCreationMethod = method;
                    rlCreationMethod.setAccessible(true);
                    plugin.getLogger().info("Found ResourceLocation parse method");
                    return;
                }
            }
            
            Constructor<?>[] constructors = resourceLocationClass.getConstructors();
            for (Constructor<?> constructor : constructors) {
                Class<?>[] params = constructor.getParameterTypes();
                if (params.length == 2 && params[0] == String.class && params[1] == String.class) {
                    rlCreationMethod = null;
                    plugin.getLogger().info("Found ResourceLocation constructor");
                    return;
                }
            }
            
            plugin.getLogger().warning("Could not find any ResourceLocation creation method");
            
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to initialize ResourceLocation: " + e.getMessage());
        }
    }

    private String detectCraftPlayerPath() {
        String[] paths = {
            "org.bukkit.craftbukkit.entity.CraftPlayer",
            "org.bukkit.craftbukkit.entity.CraftPlayer",
        };
        
        try {
            String packageName = Bukkit.getServer().getClass().getPackage().getName();
            String[] parts = packageName.split("\\.");
            if (parts.length > 3) {
                String version = parts[3];
                if (!version.equals("craftbukkit") && !version.isEmpty()) {
                    String versionedPath = "org.bukkit.craftbukkit." + version + ".entity.CraftPlayer";
                    try {
                        Class.forName(versionedPath);
                        return versionedPath;
                    } catch (ClassNotFoundException ignored) {}
                }
            }
        } catch (Exception ignored) {}
        
        for (String path : paths) {
            try {
                Class.forName(path);
                return path;
            } catch (ClassNotFoundException ignored) {}
        }
        
        return "org.bukkit.craftbukkit.entity.CraftPlayer";
    }

    private Field findPlayerConnectionField(Class<?> clazz) {
        Field[] fields = clazz.getDeclaredFields();
        for (Field field : fields) {
            String typeName = field.getType().getSimpleName();
            if (typeName.contains("ServerGamePacketListener") || 
                typeName.contains("ServerCommonPacketListener") ||
                typeName.contains("PlayerConnection") ||
                typeName.equals("ServerGamePacketListenerImpl") ||
                typeName.equals("ServerCommonPacketListenerImpl")) {
                return field;
            }
        }
        return null;
    }

    @EventHandler
    public void onPlayerLogin(PlayerLoginEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        
        waitingForLogin.put(uuid, true);
        lastPacketTime.put(uuid, System.currentTimeMillis());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        
        if (!waitingForLogin.getOrDefault(uuid, false)) {
            return;
        }
        
        AuthManager authManager = plugin.getAuthManager();
        
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && !authManager.isAuthenticated(player)) {
                plugin.onMain(authManager.isRegistered(player.getName()), registered -> {
                    if (!player.isOnline() || registered == null) return;
                    if (registered) {
                        sendLoginScreen(player);
                    } else {
                        sendRegisterScreen(player);
                    }
                });
            }
        }, 10L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        waitingForLogin.remove(uuid);
        lastPacketTime.remove(uuid);
    }

    public void sendLoginScreen(Player player) {
        if (reflectionFailed) {
            sendChatMessage(player, false);
            return;
        }
        
        try {
            sendPluginMessage(player, "piauth:login");
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to send login screen: " + e.getMessage());
            sendChatMessage(player, false);
        }
    }

    public void sendRegisterScreen(Player player) {
        if (reflectionFailed) {
            sendChatMessage(player, true);
            return;
        }
        
        try {
            sendPluginMessage(player, "piauth:register");
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to send register screen: " + e.getMessage());
            sendChatMessage(player, true);
        }
    }

    private void sendPluginMessage(Player player, String channel) throws Exception {
        Object serverPlayer = getHandleMethod.invoke(player);
        Object playerConnection = playerConnectionField.get(serverPlayer);
        
        int messageId = ThreadLocalRandom.current().nextInt(1, 100000);
        
        String[] parts = channel.split(":");
        Object resourceLocation = createResourceLocation(parts[0], parts[1]);
        
        byte[] data = new byte[0];
        
        Object packet;
        Class<?>[] paramTypes = packetConstructor.getParameterTypes();
        
        if (paramTypes.length == 3) {
            packet = packetConstructor.newInstance(messageId, resourceLocation, data);
        } else if (paramTypes.length == 2) {
            packet = packetConstructor.newInstance(resourceLocation, data);
        } else {
            throw new RuntimeException("Unexpected packet constructor parameter count: " + paramTypes.length);
        }
        
        sendPacketMethod.invoke(playerConnection, packet);
        
        plugin.getLogger().info("Sent login plugin packet to " + player.getName());
    }

    private Object createResourceLocation(String namespace, String path) throws Exception {
        if (rlCreationMethod != null) {
            Class<?>[] params = rlCreationMethod.getParameterTypes();
            if (params.length == 2) {
                return rlCreationMethod.invoke(null, namespace, path);
            } else if (params.length == 1) {
                return rlCreationMethod.invoke(null, namespace + ":" + path);
            }
        }
        
        Constructor<?>[] constructors = resourceLocationClass.getConstructors();
        for (Constructor<?> constructor : constructors) {
            Class<?>[] params = constructor.getParameterTypes();
            if (params.length == 2 && params[0] == String.class && params[1] == String.class) {
                return constructor.newInstance(namespace, path);
            }
        }
        
        throw new RuntimeException("Cannot create ResourceLocation");
    }

    private void sendChatMessage(Player player, boolean isRegister) {
        if (isRegister) {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', "&a&l[PiAuth] &7Введите &e/piauth register <пароль> &7для регистрации"));
        } else {
            player.sendMessage(ChatColor.translateAlternateColorCodes('&', "&c&l[PiAuth] &7Введите &e/piauth login <пароль> &7для входа"));
        }
    }

    public void removePlayer(UUID uuid) {
        waitingForLogin.remove(uuid);
        lastPacketTime.remove(uuid);
    }
}