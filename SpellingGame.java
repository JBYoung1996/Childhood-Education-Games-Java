import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.JLabel;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.SwingConstants;
import javax.swing.BorderFactory;

import java.awt.FlowLayout;
import java.awt.BorderLayout;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Image;
import java.awt.Dimension;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import javax.imageio.ImageIO;

public class SpellingGame extends JFrame {
    private List<String> wordList = new ArrayList<String>();
    private int index = 0;
    private int score = 0;
    private int streak = 0;
    private int best = 0;

    private JTextField inputField = new JTextField();
    private JLabel scoreLabel = new JLabel("Score: 0 | Streak: 0 | Best: 0");
    
    private JPanel displayPanel = new JPanel();
    private JLabel wordDisplayLabel = new JLabel("", SwingConstants.CENTER);

    private JButton hintBtn = new JButton("Hint");
    private JButton resetBtn = new JButton("Reset");
    private Image backgroundImage;
    
    private final Font gameFont = new Font("Comic Sans MS", Font.BOLD, 22);
    private final String VOICE_NAME = "Microsoft Andrew Online";

    public SpellingGame() {
        loadWordsFromFile();
        loadAssets();
        setTitle("Spelling Fun!");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 500);

        JPanel mainPanel = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (backgroundImage != null) {
                    g.drawImage(backgroundImage, 0, 0, getWidth(), getHeight(), this);
                }
            }
        };
        mainPanel.setOpaque(false);
        setContentPane(mainPanel);

        displayPanel.setLayout(new BorderLayout());
        displayPanel.setPreferredSize(new Dimension(500, 100));
        displayPanel.setBackground(Color.BLACK);
        displayPanel.setOpaque(true);
        
        wordDisplayLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 60));
        wordDisplayLabel.setForeground(Color.YELLOW);
        displayPanel.add(wordDisplayLabel, BorderLayout.CENTER);

        JPanel topPanel = new JPanel(new GridBagLayout());
        topPanel.setOpaque(false);
        topPanel.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(20, 20, 20, 20);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JButton repeatBtn = new JButton("Repeat");
        repeatBtn.setFont(gameFont);
        resetBtn.setFont(gameFont);
        hintBtn.setFont(gameFont);

        inputField.setFont(new Font("Comic Sans MS", Font.BOLD, 40));
        inputField.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) { checkWord(); }
        });

        gbc.gridx = 0; gbc.gridy = 0; topPanel.add(repeatBtn, gbc);
        gbc.gridx = 1; topPanel.add(hintBtn, gbc);
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 2; topPanel.add(displayPanel, gbc);
        gbc.gridy = 2; topPanel.add(inputField, gbc);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 40, 20));
        bottomPanel.setOpaque(false);
        scoreLabel.setFont(gameFont);
        scoreLabel.setForeground(Color.WHITE);
        bottomPanel.add(scoreLabel);
        bottomPanel.add(resetBtn);

        mainPanel.add(topPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        repeatBtn.addActionListener(e -> speak(wordList.get(index)));
        resetBtn.addActionListener(e -> resetGame());
        hintBtn.addActionListener(e -> {
            inputField.setText(wordList.get(index).substring(0, 1));
            hintBtn.setEnabled(false);
        });

        setLocationRelativeTo(null);
        setVisible(true);
        updateWordDisplay();
    }

    private void updateWordDisplay() {
        wordDisplayLabel.setText(wordList.get(index).toUpperCase());
    }

    private void handleCorrect() {
        score++;
        streak++;
        if (streak > best) best = streak;
        inputField.setEditable(false);
        inputField.setBackground(Color.GREEN);

        Timer timer = new Timer(3000, new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                index++;
                if (index >= wordList.size()) { index = 0; Collections.shuffle(wordList); }
                hintBtn.setEnabled(true);
                inputField.setBackground(Color.WHITE);
                inputField.setEditable(true);
                inputField.setText("");
                updateWordDisplay();
                updateScoreBoard();
                speak(wordList.get(index));
                ((Timer)e.getSource()).stop();
            }
        });
        timer.setRepeats(false);
        timer.start();
    }

    public void speak(String text) {
        if (text == null || text.isEmpty()) return;
        // Adjusted Rate to 1 for slightly faster speech
        String ps = "Add-Type -AssemblyName System.Speech; $s = New-Object System.Speech.Synthesis.SpeechSynthesizer; try { $s.SelectVoice('" + VOICE_NAME + "') } catch {}; $s.Rate = 1; $s.Speak('" + text + "');";
        new Thread(() -> { try { Runtime.getRuntime().exec(new String[]{"powershell", "-Command", ps}); } catch (IOException e) { e.printStackTrace(); } }).start();
    }

    private void loadAssets() {
        try {
            File imgFile = new File("dv1apk-ies_logo.png");
            if (imgFile.exists()) setIconImage(ImageIO.read(imgFile));
            File bgFile = new File("background.png");
            if (bgFile.exists()) backgroundImage = ImageIO.read(bgFile);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void loadWordsFromFile() {
        try {
            List<String> lines = Files.readAllLines(Paths.get("SpellingWords.txt"));
            for (String l : lines) if (!l.trim().isEmpty()) wordList.add(l.trim());
            Collections.shuffle(wordList);
        } catch (IOException e) { System.exit(1); }
    }

    private void resetGame() {
        score = 0; streak = 0; index = 0; hintBtn.setEnabled(true);
        Collections.shuffle(wordList);
        inputField.setText("");
        updateWordDisplay();
        updateScoreBoard();
        speak(wordList.get(index));
    }

    private void checkWord() {
        String in = inputField.getText().trim().toLowerCase();
        String cur = wordList.get(index).toLowerCase();
        if (in.equals(cur)) handleCorrect();
        else { logError(cur, in); streak = 0; inputField.setText(""); updateScoreBoard(); }
    }

    private void logError(String exp, String act) {
        try (PrintWriter out = new PrintWriter(new FileWriter("errors.txt", true))) {
            out.println("Expected: " + exp + ", Input: " + act);
        } catch (IOException e) { e.printStackTrace(); }
    }

    private void updateScoreBoard() {
        scoreLabel.setText("Score: " + score + " | Streak: " + streak + " | Best: " + best);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() { 
                SpellingGame game = new SpellingGame();
                game.speak(game.wordList.get(0)); // Delay speech until UI is ready
            }
        });
    }
}