import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.FlowLayout;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Safety filter class for restricted language
class SafetyFilter {
    private static final String[] FORBIDDEN = {"fuck", "shit", "bitch", "damn"}; 

    public static boolean containsForbiddenWord(String input) {
        String lowerInput = input.toLowerCase();
        for (String word : FORBIDDEN) {
            if (lowerInput.contains(word)) return true;
        }
        return false;
    }
}

class Flashcard {
    String word, displaySyllables, phoneticSyllables;

    Flashcard(String word, String display, String phonetic) {
        this.word = word;
        this.displaySyllables = display;
        this.phoneticSyllables = phonetic;
    }
}

public class SyllableGame extends JFrame {
    private List<Flashcard> deck = new ArrayList<>();
    private int currentIndex = 0;
    private int score = 0;
    private JLabel wordLabel, syllableLabel, feedbackLabel, scoreLabel;
    private JTextField inputField;
    private JButton resetButton;
    
    // Change this to your preferred password
    private final String ADMIN_PASSWORD = "admin"; 

    private final Color friendlyTeal = new Color(70, 160, 180); 
    private final Font comicFont = new Font("Comic Sans MS", Font.BOLD, 30);

    public SyllableGame() {
        loadFromFile("syllable_data.txt");
        setTitle("Super Speller!");
        setSize(600, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setBackground(friendlyTeal);

        resetButton = new JButton("Reset Intervention");
        resetButton.setVisible(false);
        resetButton.addActionListener(e -> unlockGame());

        scoreLabel = new JLabel("Score: 0", JLabel.RIGHT);
        scoreLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 20));
        scoreLabel.setForeground(Color.WHITE);

        wordLabel = new JLabel("Spell the Word!", JLabel.CENTER);
        wordLabel.setFont(comicFont);
        wordLabel.setForeground(Color.WHITE);
        
        syllableLabel = new JLabel("---", JLabel.CENTER);
        syllableLabel.setFont(comicFont);
        syllableLabel.setForeground(Color.WHITE);
        
        feedbackLabel = new JLabel(" ", JLabel.CENTER);
        feedbackLabel.setFont(comicFont);

        inputField = new JTextField(15);
        inputField.setFont(new Font("Comic Sans MS", Font.PLAIN, 40));
        inputField.setHorizontalAlignment(JTextField.CENTER);
        inputField.addActionListener(e -> checkSpelling());

        JButton prevBtn = new JButton("<< Previous");
        JButton playBtn = new JButton("🔊 Listen");
        JButton revealBtn = new JButton("Reveal 💡");
        JButton nextBtn = new JButton("Next >>");
        JButton shuffleBtn = new JButton("Shuffle 🔀");

        playBtn.addActionListener(e -> speak(deck.get(currentIndex).word));
        revealBtn.addActionListener(e -> {
            syllableLabel.setText(deck.get(currentIndex).displaySyllables);
            speak(deck.get(currentIndex).phoneticSyllables);
        });
        prevBtn.addActionListener(e -> { currentIndex = (currentIndex - 1 + deck.size()) % deck.size(); updateDisplay(); });
        nextBtn.addActionListener(e -> { currentIndex = (currentIndex + 1) % deck.size(); updateDisplay(); });
        shuffleBtn.addActionListener(e -> { Collections.shuffle(deck); currentIndex = 0; updateDisplay(); feedbackLabel.setText("Deck Shuffled!"); });

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setOpaque(false);
        topPanel.add(scoreLabel, BorderLayout.EAST);
        topPanel.add(resetButton, BorderLayout.WEST);
        topPanel.add(feedbackLabel, BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setOpaque(false);
        centerPanel.add(wordLabel, BorderLayout.NORTH);
        centerPanel.add(syllableLabel, BorderLayout.CENTER);
        centerPanel.add(inputField, BorderLayout.SOUTH);

        JPanel bottomPanel = new JPanel(new FlowLayout());
        bottomPanel.setOpaque(false);
        bottomPanel.add(prevBtn); bottomPanel.add(playBtn); 
        bottomPanel.add(revealBtn); bottomPanel.add(nextBtn);
        bottomPanel.add(shuffleBtn);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(centerPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        
        add(mainPanel);
        updateDisplay();
    }

    private void checkSpelling() {
        String input = inputField.getText().trim();
        if (SafetyFilter.containsForbiddenWord(input)) {
            lockGame(input);
            return;
        }

        if (input.equalsIgnoreCase(deck.get(currentIndex).word)) {
            score++;
            scoreLabel.setText("Score: " + score);
            feedbackLabel.setText("You Got It! Great Job!");
            feedbackLabel.setForeground(Color.YELLOW);
            speak("Great job!");
            Timer timer = new Timer(1500, e -> { currentIndex = (currentIndex + 1) % deck.size(); updateDisplay(); });
            timer.setRepeats(false);
            timer.start();
        } else {
            feedbackLabel.setText("Try again!");
            feedbackLabel.setForeground(Color.WHITE);
            speak("Try again!");
        }
    }

    private void lockGame(String input) {
        inputField.setEnabled(false);
        feedbackLabel.setText("RESTRICTED: " + input.toUpperCase());
        feedbackLabel.setForeground(Color.RED);
        resetButton.setVisible(true);
        speak("Please use kind words.");
    }

    private void unlockGame() {
        String input = JOptionPane.showInputDialog(this, "Enter supervisor password to unlock:");
        if (ADMIN_PASSWORD.equals(input)) {
            inputField.setEnabled(true);
            inputField.setText("");
            resetButton.setVisible(false);
            feedbackLabel.setText(" ");
            updateDisplay();
        } else if (input != null) {
            JOptionPane.showMessageDialog(this, "Incorrect password!");
        }
    }

    private void loadFromFile(String filename) {
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split("\\|");
                if (parts.length == 3) deck.add(new Flashcard(parts[0], parts[1], parts[2]));
            }
        } catch (IOException e) { wordLabel.setText("File Error"); }
    }

    private void updateDisplay() {
        if (!deck.isEmpty()) {
            wordLabel.setText("Spell: " + deck.get(currentIndex).word);
            syllableLabel.setText("---");
            inputField.setText("");
            feedbackLabel.setText(" ");
        }
    }

    private void speak(String text) {
        String command = "powershell -Command \"Add-Type -AssemblyName System.Speech; " +
                         "$synth = New-Object System.Speech.Synthesis.SpeechSynthesizer; " +
                         "try { $synth.SelectVoice('Microsoft Guy Online'); } catch { } " +
                         "$synth.Speak('" + text + "');\"";
        try { Runtime.getRuntime().exec(command); } catch (IOException e) { e.printStackTrace(); }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SyllableGame().setVisible(true));
    }
}