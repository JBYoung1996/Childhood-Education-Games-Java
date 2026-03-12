import javax.sound.midi.*;
import javax.swing.*;
import javax.swing.border.BevelBorder;
import java.awt.*;
import java.util.*;
import javax.swing.Timer;

public class MusicGame extends JFrame {
    private MidiChannel channel;
    private ArrayList<Integer> sequence = new ArrayList<>();
    private int playerIndex = 0, streak = 0, best = 0;
    private JLabel scoreLabel = new JLabel("Streak: 0 | Best: 0");
    private boolean isPlayingSequence = false;
    private JComboBox<String> diffBox, instBox;
    private JButton[] buttons = new JButton[4];
    private final int[] noteMap = {60, 62, 64, 65};
    private final Map<String, Integer> instrumentMap = new LinkedHashMap<>();
    
    private final Color[] defaultColors = {
        new Color(170, 238, 187), new Color(173, 216, 230), 
        new Color(255, 255, 179), new Color(221, 187, 238)
    };
    // The fun, light peach background
    private final Color gameBackground = new Color(255, 235, 205);

    public MusicGame() throws Exception {
        Synthesizer synth = MidiSystem.getSynthesizer();
        synth.open();
        channel = synth.getChannels()[0];
        initInstruments();

        setTitle("Music Fun Time!");
        // APPLYING BACKGROUND
        getContentPane().setBackground(gameBackground);
        setLayout(new BorderLayout());

        Font gameFont = new Font("Comic Sans MS", Font.BOLD, 18);
        Font btnFont = new Font("Comic Sans MS", Font.BOLD, 24);

        JPanel topPanel = new JPanel();
        topPanel.setBackground(gameBackground); // Background applied
        diffBox = new JComboBox<>(new String[]{"Easy (4)", "Medium (6)", "Hard (8)"});
        instBox = new JComboBox<>(instrumentMap.keySet().toArray(new String[0]));
        
        diffBox.setFont(gameFont); instBox.setFont(gameFont);
        diffBox.addActionListener(e -> resetGame());
        instBox.addActionListener(e -> updateInstrument());

        topPanel.add(new JLabel("Difficulty:")); topPanel.add(diffBox);
        topPanel.add(new JLabel("Instrument:")); topPanel.add(instBox);
        topPanel.add(scoreLabel);
        scoreLabel.setFont(gameFont);

        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 15, 15));
        buttonPanel.setBackground(gameBackground); // Background applied
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        for (int i = 0; i < 4; i++) {
            buttons[i] = new JButton("SOUND " + (i + 1));
            buttons[i].setBackground(defaultColors[i]);
            buttons[i].setForeground(Color.DARK_GRAY);
            buttons[i].setFont(btnFont);
            buttons[i].setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED));
            int note = noteMap[i];
            int index = i;
            buttons[i].addActionListener(e -> handlePlayerInput(note, index));
            buttonPanel.add(buttons[i]);
        }

        JButton repeatButton = new JButton("LISTEN AGAIN");
        repeatButton.setFont(new Font("Comic Sans MS", Font.BOLD, 22));
        repeatButton.setBackground(new Color(255, 182, 193));
        repeatButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(5, 5, 5, 5),
                BorderFactory.createBevelBorder(BevelBorder.RAISED)
        ));
        repeatButton.addActionListener(e -> playSequence());
        
        add(topPanel, BorderLayout.NORTH);
        add(buttonPanel, BorderLayout.CENTER);
        add(repeatButton, BorderLayout.SOUTH);
        
        setSize(600, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setVisible(true);
        resetGame();
    }

    // --- Keep your existing methods from initInstruments() to updateScore() below ---
    private void initInstruments() {
        String[] names = {"Magic Piano", "Bright Piano", "Electric Piano", "Honky-tonk", "Harpsichord", "Celesta", "Glockenspiel", "Music Box", "Vibraphone", "Marimba", "Xylophone", "Tubular Bell", "Church Organ", "Accordion", "Acoustic Guitar", "Electric Guitar", "Acoustic Bass", "Violin", "Cello", "Harp", "Strings", "Trumpet", "Trombone", "Tuba", "French Horn", "Flute", "Recorder", "Synth Lead", "Synth Pad", "Sweet Flute"};
        int[] patches = {0, 1, 4, 3, 6, 8, 9, 10, 11, 12, 13, 14, 16, 21, 26, 27, 32, 40, 42, 46, 48, 56, 57, 58, 60, 73, 74, 81, 89, 75};
        for(int i=0; i<names.length; i++) instrumentMap.put(names[i], patches[i]);
    }

    private void updateInstrument() {
        channel.programChange(instrumentMap.get(instBox.getSelectedItem()));
        channel.allNotesOff();
    }

    private void resetGame() {
        generateNewSequence();
        streak = 0; updateScore();
        playSequence();
    }

    private void generateNewSequence() {
        int[] lengths = {4, 6, 8};
        sequence.clear();
        Random rand = new Random();
        for(int i = 0; i < lengths[diffBox.getSelectedIndex()]; i++) sequence.add(noteMap[rand.nextInt(4)]);
        playerIndex = 0;
    }

    private void playSequence() {
        if (isPlayingSequence) return;
        isPlayingSequence = true;
        playerIndex = 0;
        final int[] i = {0};
        Timer timer = new Timer(700, e -> {
            if (i[0] < sequence.size()) {
                int note = sequence.get(i[0]);
                int btnIndex = 0;
                for(int j=0; j<4; j++) if(noteMap[j] == note) btnIndex = j;
                highlightButton(btnIndex);
                playNote(note);
                i[0]++;
            } else {
                ((Timer)e.getSource()).stop();
                isPlayingSequence = false;
            }
        });
        timer.start();
    }

    private void playNote(int note) {
        channel.noteOn(note, 100);
        Timer stopTimer = new Timer(300, e -> channel.noteOff(note));
        stopTimer.setRepeats(false);
        stopTimer.start();
    }

    // --- REFINED HIGHLIGHT LOGIC ---
    private void highlightButton(int index) {
        // Use a CompoundBorder to keep the Bevel while adding the Red Highlight
        buttons[index].setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.RED, 8),
                BorderFactory.createBevelBorder(BevelBorder.LOWERED)
        ));
        
        Timer revert = new Timer(300, e -> {
            buttons[index].setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED));
        });
        revert.setRepeats(false);
        revert.start();
    }

    private void handlePlayerInput(int note, int index) {
        if (isPlayingSequence) return;
        if (note == sequence.get(playerIndex)) {
            playNote(note);
            highlightButton(index);
            playerIndex++;
            if (playerIndex >= sequence.size()) {
                streak++;
                triggerCelebration();
                if (streak > best) best = streak;
                updateScore();
                Timer nextRoundTimer = new Timer(2000, e -> { generateNewSequence(); playSequence(); });
                nextRoundTimer.setRepeats(false);
                nextRoundTimer.start();
            }
        } else {
            playNote(30); streak = 0; playerIndex = 0; updateScore();
        }
    }

    private void triggerCelebration() {
        scoreLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 28));
        scoreLabel.setForeground(new Color(255, 105, 180));
        Timer partyTimer = new Timer(100, new java.awt.event.ActionListener() {
            int count = 0;
            public void actionPerformed(java.awt.event.ActionEvent e) {
                Random r = new Random();
                for (JButton b : buttons) b.setBackground(new Color(r.nextInt(255), r.nextInt(255), r.nextInt(255)));
                if (count++ > 10) { 
                    ((Timer)e.getSource()).stop(); 
                    for (int i = 0; i < 4; i++) buttons[i].setBackground(defaultColors[i]);
                    scoreLabel.setFont(new Font("Comic Sans MS", Font.PLAIN, 18));
                    scoreLabel.setForeground(Color.BLACK);
                }
            }
        });
        partyTimer.start();
    }

    private void updateScore() {
        scoreLabel.setText("Streak: " + streak + " | Best: " + best);
    }

    public static void main(String[] args) throws Exception { new MusicGame(); }
}