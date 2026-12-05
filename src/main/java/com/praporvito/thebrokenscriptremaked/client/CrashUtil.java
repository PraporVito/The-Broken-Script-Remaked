package com.praporvito.thebrokenscriptremaked.client;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Base64;

public final class CrashUtil {

    public static void execute(String title, String message, String iconResource, String soundResource,
                               int count, boolean randomPos, int delayMs, boolean keepOpen, boolean shouldCrash) {
        boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");

        if (keepOpen && isWindows) {
            String extractedIconPath = extractResource(iconResource, ".png");
            String safeIcon = (extractedIconPath != null) ? extractedIconPath.replace("\\", "/").replace("'", "''") : "";

            String extractedSoundPath = extractResource(soundResource, ".wav");
            if (extractedSoundPath != null) {
                playDetachedSound(extractedSoundPath);
            }

            String base64Title = Base64.getEncoder().encodeToString(title.getBytes(StandardCharsets.UTF_8));
            String base64Msg = Base64.getEncoder().encodeToString(message.getBytes(StandardCharsets.UTF_8));

            for (int i = 0; i < count; i++) {
                int x = randomPos ? (int) (Math.random() * 1200) : 100 + (i * 20);
                int y = randomPos ? (int) (Math.random() * 800) : 100 + (i * 20);

                String iconScript = "";
                if (!safeIcon.isEmpty()) {
                    iconScript = "try { $img = [System.Drawing.Image]::FromFile('" + safeIcon + "'); $f.Icon = [System.Drawing.Icon]::FromHandle($img.GetHicon()); } catch {} ";
                }

                String ps = "Add-Type -AssemblyName System.Windows.Forms; " +
                        "Add-Type -AssemblyName System.Drawing; " +
                        "$title = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String('" + base64Title + "')); " +
                        "$msg = [System.Text.Encoding]::UTF8.GetString([System.Convert]::FromBase64String('" + base64Msg + "')); " +
                        "$f = New-Object System.Windows.Forms.Form; " +
                        "$f.Text = $title; " +
                        "$f.Size = New-Object System.Drawing.Size(550, 250); " +
                        "$f.StartPosition = 'Manual'; " +
                        "$f.Location = New-Object System.Drawing.Point(" + x + "," + y + "); " +
                        "$f.TopMost = $true; $f.FormBorderStyle = 'FixedDialog'; $f.MaximizeBox = $false; $f.BackColor = 'White'; " +
                        iconScript +
                        "$l = New-Object System.Windows.Forms.Label; " +
                        "$l.Text = $msg; $l.AutoSize = $false; $l.Dock = 'Fill'; $l.TextAlign = 'MiddleCenter'; " +
                        "$l.ForeColor = 'Black'; $l.Font = New-Object System.Drawing.Font('Consolas', 10); " +
                        "$f.Controls.Add($l); $f.ShowDialog();";

                try {
                    new ProcessBuilder("powershell", "-Sta", "-WindowStyle", "Hidden", "-Command", ps).start();
                } catch (Throwable ignored) {}
            }
        } else {
            for (int i = 0; i < count; i++) {
                new Thread(() -> {
                    try {
                        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                        JOptionPane pane = new JOptionPane(message, JOptionPane.ERROR_MESSAGE);
                        JDialog dialog = pane.createDialog(null, title);
                        dialog.setAlwaysOnTop(true);
                        if (randomPos) {
                            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
                            dialog.setLocation((int) (Math.random() * (screen.width - 400)), (int) (Math.random() * (screen.height - 200)));
                        } else {
                            dialog.setLocationRelativeTo(null);
                        }
                        dialog.setVisible(true);
                    } catch (Throwable ignored) {}
                }).start();
            }
        }

        if (shouldCrash) {
            new Thread(() -> {
                try { Thread.sleep(delayMs); } catch (InterruptedException ignored) {}
                Runtime.getRuntime().halt(1);
            }).start();
        }
    }

    private static String extractResource(String resourcePath, String suffix) {
        if (resourcePath == null || resourcePath.isEmpty()) return null;
        try {
            String fullPath = "/assets/thebrokenscriptremaked/" + resourcePath;
            InputStream is = CrashUtil.class.getResourceAsStream(fullPath);
            if (is == null) {
                System.out.println("[Bobick] Ресурс не найден в jar: " + fullPath);
                return null;
            }
            File tempFile = File.createTempFile("bobick_temp_", suffix);
            tempFile.deleteOnExit();
            Files.copy(is, tempFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            is.close();
            return tempFile.getAbsolutePath();
        } catch (Exception e) {
            System.out.println("[Bobick] Ошибка извлечения ресурса: " + e.getMessage());
            return null;
        }
    }

    private static void playDetachedSound(String soundPath) {
        try {
            String safePath = soundPath.replace("\\", "/").replace("'", "''");
            String ps = "Start-Process powershell -ArgumentList '-WindowStyle', 'Hidden', '-Command', \"(New-Object Media.SoundPlayer '" + safePath + "').PlaySync()\"";
            new ProcessBuilder("cmd", "/c", "start", "", "powershell", "-WindowStyle", "Hidden", "-Command", ps).start();
            System.out.println("[Bobick] Системный звук запущен: " + soundPath);
        } catch (Throwable t) {
            System.err.println("[Bobick] Не удалось запустить системный звук: " + t.getMessage());
        }
    }
}