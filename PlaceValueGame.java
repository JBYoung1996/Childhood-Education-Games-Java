/**
 * Author: Jordon Youngblood
 * Version: 1.5
 * * COPYRIGHT NOTICE:
 * This software is provided "as is", without warranty of any kind, express or implied.
 * In no event shall the author be held liable for any claim, damages, or other 
 * liability, whether in an action of contract, tort or otherwise, arising from, 
 * out of, or in connection with the software or the use or other dealings in the software.
 */

import javax.swing.JFrame; // Window container for the application
import javax.swing.JPanel; // Container for drawing and UI components
import javax.swing.JButton; // Clickable button for game reset
import javax.swing.JLabel; // Text display for stats and goal
import javax.swing.JOptionPane; // Dialog box for victory notification
import javax.swing.SwingUtilities; // Ensures thread safety for Swing components
import javax.swing.SwingConstants; // Constants for alignment
import javax.swing.Timer; // Timing mechanism for animations
import java.awt.BorderLayout; // Layout manager for organizing components
import java.awt.Color; // Color support for painting
import java.awt.Graphics; // Drawing context for rendering
import java.awt.Point; // Coordinates for tracking object positions
import java.awt.Rectangle; // Boundaries for zones and hit-testing
import java.awt.Font; // Styling for text
import java.awt.event.MouseAdapter; // Listener for mouse input events
import java.awt.event.MouseEvent; // Data about mouse clicks/movements
import java.awt.event.MouseMotionAdapter; // Listener for dragging events
import java.util.ArrayList; // Dynamic array to store lists of items
import java.util.List; // Interface for list structures
import java.util.Random; // Random number generation for game logic
import java.util.Iterator; // Used to safely remove items while looping

/**
 * Main game class extending JFrame to provide the window application interface.
 */
public class PlaceValueGame extends JFrame {
    private int targetNumber; // The number the player must construct
    private List<Point> onesPositions = new ArrayList<Point>(); // Collection of coordinates for 'ones' units
    private List<Point> tensPositions = new ArrayList<Point>(); // Collection of coordinates for 'tens' blocks
    private List<Particle> particles = new ArrayList<Particle>(); // Active confetti particles on screen
    private Point draggedPoint = null; // Currently selected item's coordinates during a drag
    private boolean isDraggingTens = false; // Flag to identify which type of item is being held
    private boolean isPickingUp = false; // Flag to check if an existing item is being moved
    private boolean won = false; // State flag to check if the goal is met
    private int animationTimer = 0; // Counter for oscillating animations

    private int score = 0; // Cumulative player points
    private int streak = 0; // Consecutive correct completions
    private int bestStreak = 0; // Highest recorded streak

    private JLabel goalLabel; // Displays the current target
    private JLabel blueCountLabel; // Displays number of 'tens' units
    private JLabel redCountLabel; // Displays number of 'ones' units
    private JLabel statsLabel; // Displays game progression metrics
    private GamePanel gamePanel; // Custom panel for game rendering

    /**
     * Constructor sets up the window frame and initializes game components.
     */
    public PlaceValueGame() {
        setTitle("Place Value Adventure!"); // Window title
        setSize(1024, 768); // Window dimensions
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); // Terminates process on exit

        // Timer triggers every 33ms (~30 FPS) to update UI and move particles
        Timer particleTimer = new Timer(33, e -> {
            animationTimer++; // Increment timer for animation curves
            updateParticles(); // Move active particles
            gamePanel.repaint(); // Redraw screen
        });
        particleTimer.start(); // Begin game loop

        generateNewTarget(); // Initialize the first target

        // Header Label: Instructions and target number
        goalLabel = new JLabel("Help the Monster find: " + targetNumber, SwingConstants.CENTER);
        goalLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 30));
        add(goalLabel, BorderLayout.NORTH); // Placed at the top of the window

        gamePanel = new GamePanel(); // Initializes the main game drawing area
        gamePanel.setLayout(null); // Allows absolute positioning for drag-and-drop

        // Setup labels for status monitoring
        blueCountLabel = new JLabel("Tens in Zone: 0");
        blueCountLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 20));
        redCountLabel = new JLabel("Ones in Zone: 0");
        redCountLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 20));
        statsLabel = new JLabel("Score: 0 | Streak: 0 | Best: 0");
        statsLabel.setFont(new Font("Comic Sans MS", Font.BOLD, 20));

        // Add labels to the game panel
        gamePanel.add(blueCountLabel);
        gamePanel.add(redCountLabel);
        gamePanel.add(statsLabel);
        add(gamePanel, BorderLayout.CENTER); // Main area fills the center

        // Bottom control bar
        JPanel controlPanel = new JPanel();
        JButton bReset = new JButton("Reset Game"); // Button triggers score reset
        bReset.addActionListener(e -> resetStats()); // Listener links button to reset logic
        controlPanel.add(bReset);
        add(controlPanel, BorderLayout.SOUTH); // Positioned at the bottom

        setLocationRelativeTo(null); // Centers window on screen
    }

    /**
     * Loops through particle list to update movement and remove dead objects.
     */
    private void updateParticles() {
        Iterator<Particle> iterator = particles.iterator(); // Safe iteration for list deletion
        while (iterator.hasNext()) {
            Particle p = iterator.next(); // Access the current particle
            p.update(); // Apply movement/lifespan logic
            if (p.isDead()) {
                iterator.remove(); // Removes particle from memory when finished
            }
        }
    }

    /**
     * Populates the list with confetti objects for a visual effect.
     */
    private void spawnConfetti() {
        Random rand = new Random(); // RNG for randomness in particle properties
        int w = getWidth(); // Window width to spread particles
        for (int i = 0; i < 100; i = i + 1) { // Create 100 particles
            particles.add(new Particle(rand.nextInt(w), -10, rand)); // Add to list at top
        }
    }

    /**
     * Resets game data to initial states.
     */
    private void resetStats() {
        score = 0; // Wipe score
        streak = 0; // Reset streak
        bestStreak = 0; // Wipe best streak
        tensPositions.clear(); // Clear all objects from the game board
        onesPositions.clear(); // Clear all objects from the game board
        won = false; // Reset game state
        generateNewTarget(); // Set a new number challenge
        goalLabel.setText("Help the Monster find: " + targetNumber); // Refresh UI
        updateGameState(); // Perform logic check
    }

    /**
     * Analyzes zones to update count and check if player met the goal.
     */
    private void updateGameState() {
        int w = gamePanel.getWidth(); // Board width
        int h = gamePanel.getHeight(); // Board height
        if (w == 0) return; // Prevent division errors if window hasn't finished loading

        int margin = w / 40; // Responsive padding
        int zoneWidth = (w - (3 * margin)) / 2; // Zone width calculation
        Rectangle blueZone = new Rectangle(margin, h / 10, zoneWidth, h * 5 / 10); // Area for tens
        Rectangle redZone = new Rectangle(2 * margin + zoneWidth, h / 10, zoneWidth, h * 5 / 10); // Area for ones

        // Counting objects in zones
        int blueCount = 0;
        for (Point p : tensPositions) {
            if (blueZone.contains(p)) blueCount = blueCount + 1; // Check inclusion in blue rectangle
        }

        int redCount = 0;
        for (Point p : onesPositions) {
            if (redZone.contains(p)) redCount = redCount + 1; // Check inclusion in red rectangle
        }

        // Updating count labels
        blueCountLabel.setText("Tens in Zone: " + blueCount);
        redCountLabel.setText("Ones in Zone: " + redCount);
        statsLabel.setText("Score: " + score + " | Streak: " + streak + " | Best: " + bestStreak);

        // Positioning labels
        blueCountLabel.setBounds(blueZone.x + 20, blueZone.y + 20, 200, 30);
        redCountLabel.setBounds(redZone.x + 20, redZone.y + 20, 200, 30);
        statsLabel.setBounds(20, 20, 400, 30);

        // Win check: Tens * 10 + Ones == Target
        won = ((blueCount * 10) + redCount == targetNumber && targetNumber > 0);
        gamePanel.repaint(); // Force refresh of visuals
    }

    /**
     * Randomly generates the number to reach (10-99).
     */
    private void generateNewTarget() {
        targetNumber = new Random().nextInt(90) + 10; // Random int 10-99
        won = false; // Reset state
    }

    /**
     * Simple inner class to manage particle logic.
     */
    class Particle {
        double x, y, dx, dy; // Physics vectors
        int life = 100; // Lifetime counter
        Color color; // Unique particle color

        Particle(int x, int y, Random rand) {
            this.x = x; // Start X
            this.y = y; // Start Y
            this.dx = rand.nextDouble() * 2 - 1; // Horizontal speed
            this.dy = rand.nextDouble() * 3 + 2; // Downward gravity
            this.color = new Color(rand.nextInt(256), rand.nextInt(256), rand.nextInt(256)); // Random RGB
        }

        void update() {
            x = x + dx; // Update horizontal position
            y = y + dy; // Update vertical position
            life = life - 1; // Decay lifespan
        }

        boolean isDead() {
            return y > 768 || life <= 0; // Check bounds and lifespan
        }
    }

    /**
     * Inner class to handle custom visual rendering and input detection.
     */
    class GamePanel extends JPanel {
        GamePanel() {
            setBackground(new Color(173, 216, 230)); // Sky blue background
            
            // Mouse Interaction Logic
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    // Try to pick up existing item (Reverse loop for top-down hit detection)
                    for (int i = tensPositions.size() - 1; i >= 0; i = i - 1) {
                        if (new Rectangle(tensPositions.get(i).x, tensPositions.get(i).y, 35, 100).contains(e.getPoint())) {
                            draggedPoint = tensPositions.remove(i); // Take object out of list
                            isDraggingTens = true; // Set type
                            isPickingUp = true; // Mark as picked up
                            updateGameState(); // Refresh labels
                            return;
                        }
                    }
                    for (int i = onesPositions.size() - 1; i >= 0; i = i - 1) {
                        if (new Rectangle(onesPositions.get(i).x, onesPositions.get(i).y, 40, 40).contains(e.getPoint())) {
                            draggedPoint = onesPositions.remove(i);
                            isDraggingTens = false;
                            isPickingUp = true;
                            updateGameState();
                            return;
                        }
                    }
                    // Handle creating new item from source zones
                    int w = getWidth();
                    int h = getHeight();
                    int margin = w / 40;
                    int zoneWidth = (w - (3 * margin)) / 2;
                    Rectangle blueZone = new Rectangle(margin, h / 10, zoneWidth, h * 5 / 10);
                    Rectangle redZone = new Rectangle(2 * margin + zoneWidth, h / 10, zoneWidth, h * 5 / 10);
                    if (blueZone.contains(e.getPoint())) {
                        draggedPoint = new Point(e.getX() - 17, e.getY() - 50); // Create new ten
                        isDraggingTens = true;
                        isPickingUp = false;
                    } else if (redZone.contains(e.getPoint())) {
                        draggedPoint = new Point(e.getX() - 20, e.getY() - 20); // Create new one
                        isDraggingTens = false;
                        isPickingUp = false;
                    }
                }
                
                @Override
                public void mouseReleased(MouseEvent e) {
                    if (draggedPoint != null) {
                        int w = getWidth();
                        int h = getHeight();
                        int margin = w / 40;
                        int zoneWidth = (w - (3 * margin)) / 2;
                        Rectangle trashZone = new Rectangle(margin, h * 7 / 10, w - (2 * margin), h * 2 / 10); // Trash area
                        
                        // If not dropped in trash, add to appropriate list
                        if (!trashZone.contains(e.getPoint())) {
                            if (isDraggingTens) tensPositions.add(draggedPoint);
                            else onesPositions.add(draggedPoint);
                        }
                        draggedPoint = null; // Release item
                        isPickingUp = false;
                        updateGameState();
                        
                        // Victory sequence
                        if (won) {
                            spawnConfetti(); // Trigger celebration
                            score = score + 10; // Add score
                            streak = streak + 1; // Increment streak
                            if (streak > bestStreak) bestStreak = streak; // Update best streak
                            JOptionPane.showMessageDialog(null, "Yippee! You did it!"); // Notify user
                            generateNewTarget(); // Next round
                            tensPositions.clear(); // Clear board
                            onesPositions.clear();
                            goalLabel.setText("Help the Monster find: " + targetNumber);
                            updateGameState();
                        }
                    }
                }
            });
            
            // Handle dragging the object with the cursor
            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseDragged(MouseEvent e) {
                    if (draggedPoint != null) {
                        draggedPoint.setLocation(e.getX() - 20, e.getY() - 20); // Sync point to cursor
                        repaint(); // Redraw for visual feedback
                    }
                }
            });
        }
        
        /**
         * Helper: draws a 'sunken' UI box with shading.
         */
        private void drawIndentedZone(Graphics g, int x, int y, int w, int h, Color baseColor) {
            g.setColor(baseColor);
            g.fillRect(x, y, w, h); // Fill main area
            g.setColor(Color.DARK_GRAY);
            g.drawRect(x, y, w, h); // Outline
            g.setColor(new Color(200, 200, 200)); // Highlight
            g.drawLine(x, y, x + w, y); // Top border
            g.drawLine(x, y, x, y + h); // Left border
            g.setColor(Color.WHITE); // Shadow
            g.drawLine(x + w, y, x + w, y + h); // Right border
            g.drawLine(x, y + h, x + w, y + h); // Bottom border
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g); // Clear frame
            int w = getWidth();
            int h = getHeight();
            int margin = w / 40;
            int zoneWidth = (w - (3 * margin)) / 2;
            Rectangle blueZone = new Rectangle(margin, h / 10, zoneWidth, h * 5 / 10);
            Rectangle redZone = new Rectangle(2 * margin + zoneWidth, h / 10, zoneWidth, h * 5 / 10);
            Rectangle trashZone = new Rectangle(margin, h * 7 / 10, w - (2 * margin), h * 2 / 10);
            
            // Draw boxes
            drawIndentedZone(g, blueZone.x, blueZone.y, blueZone.width, blueZone.height, new Color(200, 220, 255));
            drawIndentedZone(g, redZone.x, redZone.y, redZone.width, redZone.height, new Color(255, 220, 220));
            drawIndentedZone(g, trashZone.x, trashZone.y, trashZone.width, trashZone.height, new Color(220, 240, 220));

            // Monster logic: Sine wave creates a bobbing animation
            int bob = (int) (Math.sin(animationTimer * 0.2) * 10);
            int mouthAngle = Math.min(180, 20 + (streak * 45)); // Mouth widens as streak increases

            // Monster body
            g.setColor(won ? Color.GREEN : new Color(255, 165, 0));
            g.fillOval(w - 150, 20 + bob, 100, 100);
            g.setColor(Color.BLACK); // Eyes
            g.fillOval(w - 130, 40 + bob, 15, 15);
            g.fillOval(w - 85, 40 + bob, 15, 15);
            g.drawArc(w - 125, 70 + bob, 50, 20, 180, mouthAngle); // Mouth
                     
            g.setColor(Color.DARK_GRAY);
            g.setFont(new Font("Comic Sans MS", Font.PLAIN, 20));
            g.drawString("TRASH CAN", w / 2 - 50, trashZone.y + 60);
            
            // Draw Tens: blue elongated blocks
            for (Point p : tensPositions) {
                g.setColor(new Color(65, 105, 225));
                g.fillRoundRect(p.x, p.y, 35, 100, 10, 10);
                g.setColor(new Color(40, 70, 160));
                g.drawRoundRect(p.x, p.y, 35, 100, 10, 10);
                for (int i = 1; i < 10; i = i + 1) { // Segment lines for tens blocks
                    g.drawLine(p.x, p.y + (i * 10), p.x + 35, p.y + (i * 10));
                }
            }
            // Draw Ones: yellow square blocks
            for (Point p : onesPositions) {
                g.setColor(new Color(255, 215, 0));
                g.fillRoundRect(p.x, p.y, 40, 40, 8, 8);
                g.setColor(new Color(184, 134, 11));
                g.drawRoundRect(p.x, p.y, 40, 40, 8, 8);
                g.drawRect(p.x + 8, p.y + 8, 24, 24); // Decorative center square
            }
            // Draw dragged item
            if (draggedPoint != null) {
                if (isDraggingTens) {
                    g.setColor(new Color(65, 105, 225));
                    g.fillRoundRect(draggedPoint.x, draggedPoint.y, 35, 100, 10, 10);
                } else {
                    g.setColor(new Color(255, 215, 0));
                    g.fillRoundRect(draggedPoint.x, draggedPoint.y, 40, 40, 8, 8);
                }
            }
            // Draw all particles
            for (int i = 0; i < particles.size(); i = i + 1) {
                Particle p = particles.get(i);
                g.setColor(p.color);
                g.fillRect((int)p.x, (int)p.y, 8, 8);
            }
        }
    }
    
    // Main thread entry point
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() {
                PlaceValueGame game = new PlaceValueGame(); // Create game instance
                game.setVisible(true); // Show window
            }
        });
    }
}