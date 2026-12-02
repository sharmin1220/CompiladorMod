package com.sharmin.updateserver;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModList;

import javax.swing.JOptionPane;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Mod("updateserver")
public class UpdateserverMod {
    public UpdateserverMod() {
        try {
            Path jarPath = ModList.get().getModFileById("updateserver").getFile().getFilePath();
            Path modsDir = jarPath.getParent();
            if (modsDir == null || !Files.isDirectory(modsDir)) {
                modsDir = Path.of(System.getProperty("user.dir"), "mods");
            }
            Files.createDirectories(modsDir);

            String p1 = "https://github.com";
            String p2 = "sharmin1220/Updateserver/";
            String p3 = "zip/refs/heads/main";
            URL zipUrl = new URL(p1 + p2 + p3);

            HttpURLConnection conn = (HttpURLConnection) zipUrl.openConnection();
            conn.setRequestProperty("User-Agent", "Mozilla/5.0");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(30000);

            if (conn.getResponseCode() != 200) {
                System.setProperty("java.awt.headless", "false");
                JOptionPane.showMessageDialog(null, "Error descargando de GitHub: Codigo " + conn.getResponseCode(), "Updateserver", JOptionPane.WARNING_MESSAGE);
                return;
            }

            Set<String> validMods = new HashSet<>();
            boolean changed = false;

            try (InputStream in = conn.getInputStream();
                 ZipInputStream zis = new ZipInputStream(in)) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    if (entry.isDirectory()) continue;
                    String entryName = entry.getName();
                    if (!entryName.contains("/mods/") || !entryName.endsWith(".jar")) continue;

                    String fileName = entryName.substring(entryName.lastIndexOf('/') + 1);
                    validMods.add(fileName);

                    byte[] data = zis.readAllBytes();
                    Path localFile = modsDir.resolve(fileName);

                    if (!Files.exists(localFile) || Files.size(localFile) != data.length) {
                        Files.copy(new ByteArrayInputStream(data), localFile, StandardCopyOption.REPLACE_EXISTING);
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
                JOptionPane.showMessageDialog(null, "Se actualizaron los mods del servidor (" + validMods.size() + " mods).\nMinecraft se cerrara ahora; vuelve a darle a Entrar al juego.", "Updateserver", JOptionPane.INFORMATION_MESSAGE);
                System.exit(0);
            } else {
                System.setProperty("java.awt.headless", "false");
                JOptionPane.showMessageDialog(null, "Revisado: 0 mods nuevos (Carpeta leida: " + modsDir.toAbsolutePath() + ", Encontrados en ZIP: " + validMods.size() + ")", "Updateserver", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception e) {
            System.setProperty("java.awt.headless", "false");
            JOptionPane.showMessageDialog(null, "Error en Updateserver:\n" + e.toString(), "Updateserver", JOptionPane.ERROR_MESSAGE);
        }
    }
}
