package cl.facumc.reportes;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class FacuReportes extends JavaPlugin implements CommandExecutor, TabCompleter {

    private File reportesFile;
    private FileConfiguration reportesConfig;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        crearArchivoReportes();

        if (getCommand("report") != null) {
            getCommand("report").setExecutor(this);
            getCommand("report").setTabCompleter(this);
        }
        if (getCommand("reportes") != null) {
            getCommand("reportes").setExecutor(this);
            getCommand("reportes").setTabCompleter(this);
        }

        getLogger().info("FacuReportes v1.0 activado correctamente!");
    }

    private String msg(String ruta) {
        String prefix = getConfig().getString("prefix", "&8[&c&lREPORTES&8] &r");
        String texto = getConfig().getString("mensajes." + ruta, "");
        return ChatColor.translateAlternateColorCodes('&', prefix + texto);
    }

    private String color(String texto) {
        return ChatColor.translateAlternateColorCodes('&', texto);
    }

    private void crearArchivoReportes() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        reportesFile = new File(getDataFolder(), "reportes.yml");
        if (!reportesFile.exists()) {
            try {
                reportesFile.createNewFile();
            } catch (IOException e) {
                getLogger().severe("No se pudo crear reportes.yml");
            }
        }
        reportesConfig = YamlConfiguration.loadConfiguration(reportesFile);
    }

    private void guardarReportes() {
        try {
            reportesConfig.save(reportesFile);
        } catch (IOException e) {
            getLogger().severe("No se pudo guardar reportes.yml");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("report")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(msg("solo-jugadores"));
                return true;
            }

            if (args.length < 2) {
                player.sendMessage(msg("uso-report"));
                return true;
            }

            String acusado = args[0];
            if (acusado.equalsIgnoreCase(player.getName())) {
                player.sendMessage(msg("auto-reporte"));
                return true;
            }

            StringBuilder motivoBuilder = new StringBuilder();
            for (int i = 1; i < args.length; i++) {
                motivoBuilder.append(args[i]).append(" ");
            }
            String motivo = motivoBuilder.toString().trim();

            int siguienteId = reportesConfig.getInt("contador", 0) + 1;
            reportesConfig.set("contador", siguienteId);

            String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
            String ubicacion = player.getWorld().getName() + " (" +
                    player.getLocation().getBlockX() + ", " +
                    player.getLocation().getBlockY() + ", " +
                    player.getLocation().getBlockZ() + ")";

            String ruta = "lista." + siguienteId;
            reportesConfig.set(ruta + ".autor", player.getName());
            reportesConfig.set(ruta + ".acusado", acusado);
            reportesConfig.set(ruta + ".motivo", motivo);
            reportesConfig.set(ruta + ".fecha", fecha);
            reportesConfig.set(ruta + ".ubicacion", ubicacion);
            guardarReportes();

            player.sendMessage(msg("reporte-enviado").replace("%id%", String.valueOf(siguienteId)));
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.2f);

            String prefix = color(getConfig().getString("prefix", "&8[&c&lREPORTES&8] &r"));
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.hasPermission("facureportes.admin")) {
                    online.sendMessage("");
                    online.sendMessage(prefix + ChatColor.YELLOW + "¡Nuevo reporte (#" + siguienteId + ")!");
                    online.sendMessage(ChatColor.GRAY + "  De: " + ChatColor.WHITE + player.getName() +
                            ChatColor.GRAY + " -> Contra: " + ChatColor.RED + acusado);
                    online.sendMessage(ChatColor.GRAY + "  Motivo: " + ChatColor.YELLOW + motivo);
                    online.sendMessage(ChatColor.GRAY + "  Mundo: " + ChatColor.AQUA + ubicacion);
                    online.sendMessage("");
                    online.playSound(online.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.5f);
                }
            }
            return true;
        }

            if (command.getName().equalsIgnoreCase("reportes")) {
            if (!sender.hasPermission("facureportes.admin")) {
                sender.sendMessage(msg("sin-permiso"));
                return true;
            }

            String prefix = color(getConfig().getString("prefix", "&8[&c&lREPORTES&8] &r"));

            if (args.length == 0) {
                ConfigurationSection seccion = reportesConfig.getConfigurationSection("lista");
                if (seccion == null || seccion.getKeys(false).isEmpty()) {
                    sender.sendMessage(msg("sin-reportes"));
                    return true;
                }

                sender.sendMessage(prefix + ChatColor.GOLD + "Lista de reportes activos:");
                for (String id : seccion.getKeys(false)) {
                    String autor = reportesConfig.getString("lista." + id + ".autor");
                    String acusado = reportesConfig.getString("lista." + id + ".acusado");
                    String motivo = reportesConfig.getString("lista." + id + ".motivo");
                    String fecha = reportesConfig.getString("lista." + id + ".fecha");
                    String ubicacion = reportesConfig.getString("lista." + id + ".ubicacion");

                    sender.sendMessage(ChatColor.DARK_GRAY + "----------------------------------------");
                    sender.sendMessage(ChatColor.YELLOW + "ID #" + id + ChatColor.GRAY + " [" + fecha + "]");
                    sender.sendMessage(ChatColor.WHITE + "  " + autor + ChatColor.GRAY + " reportó a " + ChatColor.RED + acusado);
                    sender.sendMessage(ChatColor.GRAY + "  Motivo: " + ChatColor.WHITE + motivo);
                    sender.sendMessage(ChatColor.GRAY + "  Lugar: " + ChatColor.AQUA + ubicacion);
                }
                sender.sendMessage(ChatColor.DARK_GRAY + "----------------------------------------");
                sender.sendMessage(ChatColor.GRAY + "Usa " + ChatColor.YELLOW + "/reportes borrar <id>" + ChatColor.GRAY + " para cerrar uno.");
                return true;
            }

            if (args[0].equalsIgnoreCase("reload")) {
                reloadConfig();
                sender.sendMessage(prefix + ChatColor.GREEN + "Configuración recargada correctamente.");
                return true;
            }

            if (args[0].equalsIgnoreCase("limpiar")) {
                reportesConfig.set("lista", null);
                reportesConfig.set("contador", 0);
                guardarReportes();
                sender.sendMessage(msg("reportes-limpiados"));
                return true;
            }

            if (args[0].equalsIgnoreCase("borrar")) {
                if (args.length < 2) {
                    sender.sendMessage(msg("uso-borrar"));
                    return true;
                }
                String id = args[1];
                if (!reportesConfig.contains("lista." + id)) {
                    sender.sendMessage(msg("reporte-no-existe").replace("%id%", id));
                    return true;
                }
                reportesConfig.set("lista." + id, null);
                guardarReportes();
                sender.sendMessage(msg("reporte-borrado").replace("%id%", id));
                return true;
            }

            sender.sendMessage(msg("subcomando-invalido"));
            return true;
        }

        return false;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("report")) {
            if (args.length == 1) {
                return null;
            }
            if (args.length == 2) {
                return getConfig().getStringList("motivos-sugeridos");
            }
        }
        if (command.getName().equalsIgnoreCase("reportes") && sender.hasPermission("facureportes.admin")) {
            if (args.length == 1) {
                return Arrays.asList("borrar", "limpiar", "reload");
            }
            if (args.length == 2 && args[0].equalsIgnoreCase("borrar")) {
                ConfigurationSection seccion = reportesConfig.getConfigurationSection("lista");
                if (seccion != null) {
                    return new ArrayList<>(seccion.getKeys(false));
                }
            }
        }
        return Collections.emptyList();
    }
}
