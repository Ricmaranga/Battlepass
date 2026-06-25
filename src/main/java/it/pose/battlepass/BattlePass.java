package it.pose.battlepass;

import it.pose.battlepass.command.BattlePassAdminCommand;
import it.pose.battlepass.command.BattlePassCommand;
import it.pose.battlepass.config.ChallengeConfig;
import it.pose.battlepass.config.GuiConfig;
import it.pose.battlepass.config.Messages;
import it.pose.battlepass.config.PassConfig;
import it.pose.battlepass.gui.ChallengesGui;
import it.pose.battlepass.gui.GuiListener;
import it.pose.battlepass.gui.PassGui;
import it.pose.battlepass.integration.BattlePassPlaceholders;
import it.pose.battlepass.integration.EconomyHook;
import it.pose.battlepass.listener.ObjectiveListener;
import it.pose.battlepass.listener.PlayerLifecycleListener;
import it.pose.battlepass.service.BattlePassService;
import it.pose.battlepass.service.ChallengeService;
import it.pose.battlepass.service.PlayTimeTracker;
import it.pose.battlepass.service.RewardService;
import it.pose.battlepass.service.SeasonService;
import it.pose.battlepass.storage.ChallengeProgressDao;
import it.pose.battlepass.storage.Database;
import it.pose.battlepass.storage.PlayerProgressDao;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.SQLException;

public class BattlePass extends JavaPlugin {

    private static final String[] BUILTIN_TEMPLATES = {"classic", "train"};

    private Database database;
    private PassConfig passConfig;
    private ChallengeConfig challengeConfig;
    private GuiConfig guiConfig;
    private Messages messages;
    private BattlePassService battlePassService;
    private ChallengeService challengeService;
    private PlayTimeTracker playTimeTracker;
    private EconomyHook economyHook;
    private BattlePassPlaceholders placeholders;
    private GuiConfig guiConfig;

    private static final String[] BUILTIN_TEMPLATES = {"classic", "train"};

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResourceIfMissing("pass.yml");
        saveResourceIfMissing("challenges.yml");
        saveResourceIfMissing("gui.yml");
        for (String t : BUILTIN_TEMPLATES) {
            saveResourceIfMissing("templates/" + t + ".yml");
        }

        guiConfig = new GuiConfig(resolveTemplateFile());
        guiConfig.load();

        messages = new Messages();
        messages.load(getConfig().getConfigurationSection("messages"));

        passConfig = new PassConfig(new File(getDataFolder(), "pass.yml"));
        passConfig.load();

        challengeConfig = new ChallengeConfig(new File(getDataFolder(), "challenges.yml"));
        challengeConfig.load();

        guiConfig = new GuiConfig(resolveTemplateFile());
        guiConfig.load();

        String dbName = getConfig().getString("storage.file", "battlepass.db");
        database = new Database(new File(getDataFolder(), dbName));
        try {
            database.open();
        } catch (SQLException ex) {
            getLogger().severe("Failed to open SQLite database: " + ex.getMessage());
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        PlayerProgressDao progressDao = new PlayerProgressDao(database);
        ChallengeProgressDao challengeDao = new ChallengeProgressDao(database);
        SeasonService seasonService = new SeasonService(passConfig);
        RewardService rewardService = new RewardService(this);
        battlePassService = new BattlePassService(this, progressDao, passConfig, rewardService, messages);
        challengeService = new ChallengeService(this, challengeConfig, challengeDao,
                seasonService, battlePassService, messages);

        economyHook = new EconomyHook(this);
        economyHook.setup();


        PassGui passGui = new PassGui(battlePassService, guiConfig);
        ChallengesGui challengesGui = new ChallengesGui(challengeService, guiConfig);

        Bukkit.getPluginManager().registerEvents(
                new PlayerLifecycleListener(this, battlePassService, challengeService), this);
        Bukkit.getPluginManager().registerEvents(new ObjectiveListener(challengeService), this);
        Bukkit.getPluginManager().registerEvents(new GuiListener(passGui), this);

        registerCommand("battlepass", new BattlePassCommand(
                this, battlePassService, seasonService, passGui, challengesGui, messages, economyHook));
        registerCommand("battlepassadmin", new BattlePassAdminCommand(this, battlePassService, messages));

        playTimeTracker = new PlayTimeTracker(this, battlePassService, challengeService);
        playTimeTracker.start();

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            placeholders = new BattlePassPlaceholders(this, battlePassService, challengeService, seasonService);
            if (placeholders.register()) {
                getLogger().info("Registered PlaceholderAPI expansion 'battlepass'.");
            }
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            battlePassService.loadOrCreate(p.getUniqueId());
            challengeService.load(p.getUniqueId());
        }

        int pluginId = 30983;
        Metrics metrics = new Metrics(this, pluginId);

        getLogger().info("BattlePass enabled. Active season: " + passConfig.season().displayName());
    }

    @Override
    public void onDisable() {
        if (playTimeTracker != null) playTimeTracker.stop();
        if (placeholders != null) placeholders.unregister();
        if (battlePassService != null) battlePassService.saveAll();
        if (challengeService != null) {
            for (Player p : Bukkit.getOnlinePlayers()) challengeService.unload(p.getUniqueId());
        }
        if (database != null) database.close();
    }

    public void reloadAllConfigs() {
        reloadConfig();
        messages.load(getConfig().getConfigurationSection("messages"));
        passConfig.load();
        challengeConfig.load();
        guiConfig = new GuiConfig(resolveTemplateFile());
        guiConfig.load();
        challengeService.rolloverAll();
    }

    private File resolveTemplateFile() {
        File guiYml = new File(getDataFolder(), "gui.yml");
        String templateName = "classic";
        if (guiYml.exists()) {
            String value = org.bukkit.configuration.file.YamlConfiguration
                    .loadConfiguration(guiYml).getString("template", "classic");
            if (value != null && !value.isBlank()) templateName = value.trim();
        }
        File templatesDir = new File(getDataFolder(), "templates");
        File chosen = new File(templatesDir, templateName + ".yml");
        if (!chosen.exists()) {
            getLogger().warning("Template '" + templateName + "' not found in templates/, falling back to classic.");
            chosen = new File(templatesDir, "classic.yml");
        }
        getLogger().info("Using GUI template: " + templateName);
        return chosen;
    }

    private void registerCommand(String name, Object handler) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command not declared in plugin.yml: " + name);
            return;
        }
        if (handler instanceof org.bukkit.command.CommandExecutor exec) command.setExecutor(exec);
        if (handler instanceof org.bukkit.command.TabCompleter tab) command.setTabCompleter(tab);
    }

    private void saveResourceIfMissing(String resource) {
        File f = new File(getDataFolder(), resource);
        if (!f.exists()) saveResource(resource, false);
    }

    private File resolveTemplateFile() {
        File guiYml = new File(getDataFolder(), "gui.yml");
        String templateName = "classic";
        if (guiYml.exists()) {
            String value = org.bukkit.configuration.file.YamlConfiguration
                    .loadConfiguration(guiYml).getString("template", "classic");
            if (value != null && !value.isBlank()) templateName = value.trim();
        }
        File templatesDir = new File(getDataFolder(), "templates");
        File chosen = new File(templatesDir, templateName + ".yml");
        if (!chosen.exists()) {
            getLogger().warning("Template '" + templateName + "' not found in templates/, falling back to classic.");
            chosen = new File(templatesDir, "classic.yml");
        }
        getLogger().info("Using GUI template: " + templateName);
        return chosen;
    }
}
