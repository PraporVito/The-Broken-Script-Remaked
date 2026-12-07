package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import javax.imageio.ImageIO;
import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public final class CrashUtil {
    private CrashUtil() {}

    public static void execute(String title, String message, String iconResource, String soundResource,
                               int count, boolean randomPos, int delayMs, boolean keepOpen, boolean shouldCrash) {
        int safeCount = Math.max(1, count);

        // Вытаскиваем ресурсы штатным ResourceManager Майнкрафта — он 100% видит всё и в IDE, и в .jar
        File iconFile = extractAssetToTemp(iconResource, ".png");
        File soundFile = extractAssetToTemp(soundResource, ".wav");

        if (keepOpen) {
            launchDetachedProcess(title, message, iconFile, soundFile, safeCount, randomPos);
        } else {
            if (soundFile != null) playSoundFile(soundFile, null);
            showPopups(title, message, iconFile, safeCount, randomPos, null);
        }

        if (shouldCrash) {
            Thread crashThread = new Thread(() -> {
                try {
                    if (delayMs > 0) Thread.sleep(delayMs);
                } catch (InterruptedException ignored) {}
                Runtime.getRuntime().halt(0);
            }, "Tbsr-Crash-Thread");
            crashThread.start();
        }
    }

    private static File extractAssetToTemp(String resourcePath, String suffix) {
        if (resourcePath == null || resourcePath.isEmpty()) return null;
        String cleanPath = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;

        try {
            ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, cleanPath);
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (res.isPresent()) {
                File temp = File.createTempFile("tbsr_res_", suffix);
                temp.deleteOnExit();
                try (InputStream is = res.get().open()) {
                    Files.copy(is, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                return temp;
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static void launchDetachedProcess(String title, String message, File iconFile,
                                              File soundFile, int count, boolean randomPos) {
        try {
            String classPath = getCodeClassPath();
            if (classPath == null) {
                if (soundFile != null) playSoundFile(soundFile, null);
                showPopups(title, message, iconFile, count, randomPos, null);
                return;
            }

            List<String> command = new ArrayList<>();
            command.add(getJavaExecutable());
            command.add("-Xmx128m");
            command.add("-cp");
            command.add(classPath);
            command.add(CrashUtil.class.getName());
            command.add(title != null ? title : "FATAL ERROR");
            command.add(message != null ? message : "");
            command.add(iconFile != null ? iconFile.getAbsolutePath() : "");
            command.add(soundFile != null ? soundFile.getAbsolutePath() : "");
            command.add(String.valueOf(count));
            command.add(String.valueOf(randomPos));

            new ProcessBuilder(command).start();
        } catch (Exception e) {
            if (soundFile != null) playSoundFile(soundFile, null);
            showPopups(title, message, iconFile, count, randomPos, null);
        }
    }

    public static void main(String[] args) {
        if (args.length < 6) {
            System.exit(0);
            return;
        }

        String title = args[0];
        String message = args[1];
        File iconFile = args[2].isEmpty() ? null : new File(args[2]);
        File soundFile = args[3].isEmpty() ? null : new File(args[3]);
        int count = Integer.parseInt(args[4]);
        boolean randomPos = Boolean.parseBoolean(args[5]);

        if (iconFile != null) iconFile.deleteOnExit();
        if (soundFile != null) soundFile.deleteOnExit();

        AtomicInteger openWindows = new AtomicInteger(count);
        AtomicBoolean soundPlaying = new AtomicBoolean(false);

        Runnable checkExit = () -> {
            if (openWindows.get() <= 0 && !soundPlaying.get()) {
                System.exit(0);
            }
        };

        if (soundFile != null && soundFile.exists()) {
            soundPlaying.set(true);
            playSoundFile(soundFile, () -> {
                soundPlaying.set(false);
                checkExit.run();
            });
        }

        showPopups(title, message, iconFile, count, randomPos, () -> {
            openWindows.decrementAndGet();
            checkExit.run();
        });
    }
    private static void showPopups(String title, String message, File iconFile,
                                   int count, boolean randomPos, Runnable onWindowClosed) {
        System.setProperty("java.awt.headless", "false");

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}

            List<Image> icons = loadIconsFromFile(iconFile);
            Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
            Random random = new Random();
            int width = 550;
            int height = 250;

            String htmlMsg = "<html><div style='text-align: center;'>"
                    + escapeHtml(message).replace("\n", "<br>")
                    + "</div></html>";

            for (int i = 0; i < count; i++) {
                JFrame frame = new JFrame(title);
                frame.setSize(width, height);
                frame.setResizable(false);
                frame.setAlwaysOnTop(true);
                frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

                if (!icons.isEmpty()) {
                    frame.setIconImages(icons);
                }

                int x = randomPos ? random.nextInt(Math.max(1, screen.width - width)) : 100 + (i * 20);
                int y = randomPos ? random.nextInt(Math.max(1, screen.height - height)) : 100 + (i * 20);
                frame.setLocation(x, y);

                JPanel panel = new JPanel(new BorderLayout());
                panel.setBackground(Color.WHITE);
                panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

                JLabel label = new JLabel(htmlMsg, SwingConstants.CENTER);
                label.setForeground(Color.BLACK);
                label.setFont(new Font("Consolas", Font.PLAIN, 13));

                panel.add(label, BorderLayout.CENTER);
                frame.setContentPane(panel);

                if (onWindowClosed != null) {
                    frame.addWindowListener(new WindowAdapter() {
                        @Override
                        public void windowClosed(WindowEvent e) {
                            onWindowClosed.run();
                        }
                    });
                }

                frame.setVisible(true);
                frame.toFront();
            }
        });
    }

    private static List<Image> loadIconsFromFile(File iconFile) {
        List<Image> icons = new ArrayList<>();
        if (iconFile == null || !iconFile.exists()) return icons;
        try {
            BufferedImage base = ImageIO.read(iconFile);
            if (base != null) {
                icons.add(base.getScaledInstance(16, 16, Image.SCALE_SMOOTH));
                icons.add(base.getScaledInstance(32, 32, Image.SCALE_SMOOTH));
                icons.add(base.getScaledInstance(48, 48, Image.SCALE_SMOOTH));
                icons.add(base);
            }
        } catch (Exception ignored) {}
        return icons;
    }

    private static void playSoundFile(File soundFile, Runnable onFinished) {
        new Thread(() -> {
            try {
                AudioInputStream rawStream = AudioSystem.getAudioInputStream(soundFile);
                AudioFormat baseFormat = rawStream.getFormat();

                // Автоматически переводим любой 24/32-битный WAV в стандартный 16-bit PCM,
                // чтобы Java Clip гарантированно смог его проиграть
                AudioFormat pcmFormat = new AudioFormat(
                        AudioFormat.Encoding.PCM_SIGNED,
                        baseFormat.getSampleRate(),
                        16,
                        baseFormat.getChannels(),
                        baseFormat.getChannels() * 2,
                        baseFormat.getSampleRate(),
                        false
                );

                AudioInputStream playableStream = AudioSystem.isConversionSupported(pcmFormat, baseFormat)
                        ? AudioSystem.getAudioInputStream(pcmFormat, rawStream)
                        : rawStream;

                Clip clip = AudioSystem.getClip();
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close();
                        try { playableStream.close(); } catch (IOException ignored) {}
                        if (onFinished != null) onFinished.run();
                    }
                });
                clip.open(playableStream);
                clip.start();
            } catch (Exception e) {
                if (onFinished != null) onFinished.run();
            }
        }, "Tbsr-Sound-Thread").start();
    }

    private static String getJavaExecutable() {
        String javaHome = System.getProperty("java.home");
        boolean isWindows = System.getProperty("os.name", "").toLowerCase().contains("win");
        File bin = new File(javaHome, "bin" + File.separator + (isWindows ? "javaw.exe" : "java"));
        return bin.exists() ? bin.getAbsolutePath() : (isWindows ? "javaw" : "java");
    }

    private static String getCodeClassPath() {
        try {
            URL url = CrashUtil.class.getResource(CrashUtil.class.getSimpleName() + ".class");
            if (url == null) return null;

            String path = url.toString();
            String relativeSuffix = CrashUtil.class.getName().replace('.', '/') + ".class";

            if (path.startsWith("union:")) {
                path = path.substring("union:".length());
                int bangIndex = path.indexOf("!/");
                if (bangIndex != -1) path = path.substring(0, bangIndex);
                path = URLDecoder.decode(path, StandardCharsets.UTF_8);
                int hashIndex = path.lastIndexOf('#');
                if (hashIndex != -1) path = path.substring(0, hashIndex);
                if (path.startsWith("/") && System.getProperty("os.name", "").toLowerCase().contains("win")) {
                    path = path.substring(1);
                }
                return new File(path).getAbsolutePath();
            }

            if (path.startsWith("jar:")) {
                path = path.substring("jar:".length());
                int bangIndex = path.indexOf("!/");
                if (bangIndex != -1) path = path.substring(0, bangIndex);
                return new File(new URI(path)).getAbsolutePath();
            }

            if (path.startsWith("file:")) {
                if (path.endsWith(relativeSuffix)) {
                    path = path.substring(0, path.length() - relativeSuffix.length());
                }
                return new File(new URI(path)).getAbsolutePath();
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "\u0026amp;")
                .replace("<", "\u0026lt;")
                .replace(">", "\u0026gt;");
    }
}
