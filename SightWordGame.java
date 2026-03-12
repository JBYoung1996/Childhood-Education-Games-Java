/*
 * Copyright (c) 2026 [Jordon Youngblood]
 * All rights reserved.
 * This software is for educational use only.
 * Commercial use is strictly prohibited.
 * * DISCLAIMER: ANY USE IS AT YOUR OWN RISK. I, JORDON YOUNGBLOOD, AM NOT RESPONSIBLE 
 * FOR THIS PROGRAM BREAKING OR CAUSING ANY DAMAGE TO ANY IMPORTANT DATABASE OR 
 * COMPUTER SYSTEMS. USE AT YOUR OWN DISCRETION.
 */

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Author: Jordon Youngblood
 * Version: 1.8
 */

// Caller: SightWordGame constructor
// Callee: ImageIO.read()
// Description: Renders the background image and handles responsive scaling.
class BackgroundPanel extends JPanel {
    private BufferedImage backgroundImage;
    public BackgroundPanel(String fileName) {
        try { backgroundImage = ImageIO.read(new File(fileName)); } 
        catch (IOException e) { System.err.println("Background image not found: " + fileName); }
    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (backgroundImage != null) g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
    }
}

public class SightWordGame extends JFrame {
    private List<String> wordBank = new ArrayList<>();
    private String targetWord;
    private int currentStreak = 0;
    private int highScore = 0;
    private long startTime;
    private JButton[] wordButtons = new JButton[4];
    private JLabel statsLabel = new JLabel();
    private JLabel promptLabel = new JLabel("Find: ");

    // Caller: main()
    // Callee: loadData(), startNewRound(), BackgroundPanel()
    // Description: Initializes UI components and primary game environment.
    public SightWordGame() {
        loadData();
        setTitle("Sight Word Fun!");
        setIconImage(new ImageIcon("dv1apk-ies_logo.png").getImage());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        
        BackgroundPanel backgroundPanel = new BackgroundPanel("background.png");
        backgroundPanel.setLayout(new BorderLayout(15, 15));
        setContentPane(backgroundPanel);

        // High-Contrast Overlay for Text
        JPanel topPanel = new JPanel(new GridLayout(2, 1)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(new Color(255, 255, 255, 180));
                g.fillRect(0, 0, getWidth(), getHeight());
                super.paintComponent(g);
            }
        };
        topPanel.setOpaque(false);
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        promptLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 42));
        promptLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statsLabel.setFont(new Font("Comic Sans MS", Font.PLAIN, 20));
        statsLabel.setHorizontalAlignment(SwingConstants.CENTER);
        topPanel.add(promptLabel);
        topPanel.add(statsLabel);
        add(topPanel, BorderLayout.NORTH);

        // High-Contrast Overlay for Buttons
        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 20, 20)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(new Color(0, 0, 50, 150));
                g.fillRect(0, 0, getWidth(), getHeight());
                super.paintComponent(g);
            }
        };
        buttonPanel.setOpaque(false);
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        
        for (int i = 0; i < 4; i++) {
            wordButtons[i] = new JButton();
            wordButtons[i].setFont(new Font("Comic Sans MS", Font.BOLD, 36));
            wordButtons[i].setBackground(new Color(255, 255, 200));
            wordButtons[i].setFocusPainted(false);
            // Caller: User Event
            // Callee: checkAnswer()
            wordButtons[i].addActionListener(e -> checkAnswer((JButton) e.getSource()));
            buttonPanel.add(wordButtons[i]);
        }
        add(buttonPanel, BorderLayout.CENTER);

        setSize(700, 500);
        updateStatsLabel();
        startNewRound();
    }

    // Caller: Constructor
    // Callee: Files.readString()
    // Description: Populates vocabulary bank and reads existing high scores from storage.
    private void loadData() {
        try {
            String content = Files.readString(Path.of("words.txt"));
            for (String w : content.split(",")) if (!w.isBlank()) wordBank.add(w.trim().toLowerCase());
        } catch (IOException e) { wordBank = Arrays.asList("the", "and", "cat", "run"); }
        
        try {
            File f = new File("highscore.txt");
            if (f.exists()) highScore = Integer.parseInt(Files.readString(f.toPath()).trim());
        } catch (Exception e) { highScore = 0; }
    }

    // Caller: Constructor, Timer (in checkAnswer)
    // Callee: speakWord(), Collections.shuffle()
    // Description: Shuffles word bank, resets button state, and triggers speech synthesis.
    private void startNewRound() {
        Collections.shuffle(wordBank);
        List<String> choices = wordBank.subList(0, Math.min(wordBank.size(), 4));
        targetWord = choices.get(new Random().nextInt(choices.size()));
        //promptLabel.setText("Find: " + targetWord);
        speakWord(targetWord);
        startTime = System.currentTimeMillis();
        for (int i = 0; i < 4; i++) {
            wordButtons[i].setText(choices.get(i));
            wordButtons[i].setBackground(new Color(255, 255, 200));
            wordButtons[i].setEnabled(true);
        }
    }

    // Caller: startNewRound()
    // Callee: Runtime.getRuntime().exec()
    // Description: Invokes native OS speech commands to provide auditory feedback.
    private void speakWord(String word) {
        try {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                Runtime.getRuntime().exec("powershell -Command Add-Type -AssemblyName System.Speech; (New-Object System.Speech.Synthesis.SpeechSynthesizer).Speak('" + word + "')");
            } else if (os.contains("mac")) {
                Runtime.getRuntime().exec("say " + word);
            }
        } catch (IOException e) { System.err.println("Speech not available."); }
    }

    // Caller: ActionListener
    // Callee: logProgress(), startNewRound(), updateStatsLabel()
    // Description: Validates user input, updates streaks, and commits new highs to disk.
    private void checkAnswer(JButton b) {
        if (b.getText().equals(targetWord)) {
            logProgress(targetWord, (System.currentTimeMillis() - startTime) / 1000.0);
            currentStreak++;
            if (currentStreak > highScore) {
                highScore = currentStreak;
                try {
                    File scoreFile = new File("highscore.txt");
                    if (!scoreFile.exists()) scoreFile.createNewFile();
                    Files.writeString(scoreFile.toPath(), String.valueOf(highScore));
                } catch (IOException e) {}
            }
            b.setBackground(Color.GREEN);
            for (JButton btn : wordButtons) btn.setEnabled(false);
            
            // Timer to handle round transitions
            javax.swing.Timer t = new javax.swing.Timer(2000, e -> { startNewRound(); updateStatsLabel(); });
            t.setRepeats(false); t.start();
        } else {
            currentStreak = 0; b.setBackground(Color.RED); updateStatsLabel();
        }
    }

    // Caller: checkAnswer()
    // Callee: FileWriter
    // Description: Logs session performance data to a text file.
    private void logProgress(String w, double s) {
        try (FileWriter fw = new FileWriter("progress_log.txt", true)) {
            fw.write(w + ": " + String.format("%.2f", s) + "s\n");
        } catch (IOException e) {}
    }

    // Caller: Constructor, checkAnswer()
    // Callee: statsLabel.setText()
    // Description: Syncs the UI label with the current streak/high-score variables.
    private void updateStatsLabel() { statsLabel.setText("Streak: " + currentStreak + " | Best: " + highScore); }

    // Caller: OS/JVM
    // Callee: SightWordGame()
    // Description: Application entry point.
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SightWordGame().setVisible(true));
    }
}