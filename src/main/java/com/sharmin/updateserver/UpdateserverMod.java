package com.sharmin.updateserver;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModList;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.swing.JOptionPane;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

@Mod("updateserver")
public class UpdateserverMod {
    public UpdateserverMod() {
        try {
            Path jarPath = ModList.get().getModFileById("updateserver").getFile().getFilePath();
            Path modsDir = jarPath.getParent();
            if (modsDir == null || !Files.isDirectory(modsDir)) {
                modsDir = Path.of(System.getProperty("user.dir"), "mods");
            }

            URL apiUrl = new URL("https://github.com");
            HttpURLConnection conn = (HttpURLConnection) apiUrl.openConnection();
            conn.setRequestProperty("User-Agent", "UpdateserverMod/1.0");
            conn.setRequestProperty("Accept", "application/vnd.github.v3+json");
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            int code = conn.getResponseCode();
            if (code != 200) {
                System.setProperty("java.awt.headless", "false");
                JOptionPane.showMessageDialog(null, "Error conectando a GitHub (Codigo " + code + ").\nVerifica que el repositorio Updateserver sea Publico y tenga la carpeta mods.", "Updateserver", JOptionPane.WARNING_MESSAGE);
                return;
            }

            JsonArray files = JsonParser.parseReader(new InputStreamReader(conn.getInputStream())).getAsJsonArray();
            Set<String> validMods = new HashSet<>();
            boolean changed = false;

            for (JsonElement elem : files) {
                JsonObject obj = elem.getAsJsonObject();
                String name = obj.get("name").getAsString();
                if (!name.endsWith(".jar")) continue;

                validMods.add(name);
                long remoteSize = obj.get("size").getAsLong();
                String downloadUrl = obj.get("download_url").getAsString();
                Path localFile = modsDir.resolve(name);

                if (!Files.exists(localFile) || Files.size(localFile) != remoteSize) {
                    try (InputStream in = new URL(downloadUrl).openStream()) {
                        Files.copy(in, localFile, StandardCopyOption.REPLACE_EXISTING);
                        changed = true;
                    }
                }
            }

            try (Stream<Path> localFiles = Files.list(modsDir)) {
                for (Path localFile : localFiles.toList()) {
                    String fileName = localFile.getFileName().toString();
                    if (fileName.endsWith(".jar")
                            && !fileName.toLowerCase().contains("updateserver")
                            && !fileName.toLowerCase().contains("tl_skin_cape")
                            && !validMods.contains(fileName)) {
                        changed = true;
                        try {
                            Files.deleteIfExists(localFile);
                        } catch (Exception locked) {
                            new ProcessBuilder("cmd", "/c", "timeout /t 3 >nul & del /f /q \"" + localFile.toAbsolutePath() + "\"").start();
                        }
                    }
                }
            }

            if (changed) {
                System.setProperty("java.awt.headless", "false");
                JOptionPane.showMessageDialog(null, "Se actualizaron los mods del servidor.\nMinecraft se cerrara ahora; vuelve a darle a Entrar al juego.", "Updateserver", JOptionPane.INFORMATION_MESSAGE);
                System.exit(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
