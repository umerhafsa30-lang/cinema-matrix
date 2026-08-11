package APP;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MegaArcadeHub extends Application {

    private static final int WIDTH = 540;
    private static final int HEIGHT = 700;
    private StackPane root;

    // 3 Lanes (0 = Left, 1 = Center, 2 = Right)
    private int currentLane = 1;
    private double targetX = 0;
    private double playerX = 0;
    private double playerY = 0;
    private double playerVY = 0;

    private boolean isJumping = false;
    private boolean isSliding = false;
    private double slideTimer = 0;

    // Track Perspective Coordinates
    private final double[] laneX = { 130, 270, 410 };
    private final double horizonY = 200;
    private final double playerBaseY = 580;

    // Obstacles & Coins
    private enum ObstacleType { LOW_BARRIER, HIGH_BARRIER, TRAIN }
    
    private static class Entity {
        int lane;
        double z; // Distance (1000 = Horizon, 0 = Player Position)
        ObstacleType type;
        boolean isCoin;
        boolean collected = false;

        Entity(int lane, double z, ObstacleType type, boolean isCoin) {
            this.lane = lane; this.z = z; this.type = type; this.isCoin = isCoin;
        }
    }

    private final List<Entity> entities = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();

    private static class Particle {
        double x, y, vx, vy, size, life = 0, maxLife;
        Color color;
        Particle(double x, double y, Color color) {
            this.x = x; this.y = y;
            this.vx = (Math.random() - 0.5) * 250;
            this.vy = (Math.random() - 0.5) * 250;
            this.size = 3 + Math.random() * 4;
            this.maxLife = 0.3 + Math.random() * 0.3;
            this.color = color;
        }
    }

    private double speed = 450;
    private int score = 0;
    private int coinsCollected = 0;
    private boolean gameOver = false;
    private double spawnTimer = 0;
    private AnimationTimer gameTimer;
    private final Random rnd = new Random();

    @Override
    public void start(Stage stage) {
        root = new StackPane();
        root.setStyle("-fx-background-color: #02020a;");

        initGame();

        Scene scene = new Scene(root, WIDTH, HEIGHT);
        
        // Key Controls (Subway Surfers Movement)
        scene.setOnKeyPressed(e -> {
            if (gameOver) return;

            if ((e.getCode() == KeyCode.LEFT || e.getCode() == KeyCode.A) && currentLane > 0) {
                currentLane--;
                playSound(800, 15);
            }
            if ((e.getCode() == KeyCode.RIGHT || e.getCode() == KeyCode.D) && currentLane < 2) {
                currentLane++;
                playSound(800, 15);
            }
            if ((e.getCode() == KeyCode.UP || e.getCode() == KeyCode.W || e.getCode() == KeyCode.SPACE) && !isJumping && !isSliding) {
                isJumping = true;
                playerVY = -550;
                playSound(1000, 30);
            }
            if ((e.getCode() == KeyCode.DOWN || e.getCode() == KeyCode.S) && !isJumping && !isSliding) {
                isSliding = true;
                slideTimer = 0.6; // 0.6 sec slide
                playSound(400, 30);
            }
        });

        stage.setTitle("🏃 SUBWAY SURFER - NEON EDITION");
        stage.setScene(scene);
        stage.setResizable(false);
        stage.show();
    }

    private void initGame() {
        entities.clear();
        particles.clear();
        currentLane = 1;
        playerX = laneX[1];
        playerY = playerBaseY;
        playerVY = 0;
        speed = 450;
        score = 0;
        coinsCollected = 0;
        gameOver = false;
        isJumping = false;
        isSliding = false;

        Canvas canvas = new Canvas(WIDTH, HEIGHT);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        root.getChildren().clear();
        root.getChildren().add(canvas);

        gameTimer = new AnimationTimer() {
            private long lastTime = -1;
            @Override
            public void handle(long now) {
                if (lastTime < 0) { lastTime = now; return; }
                double dt = (now - lastTime) / 1_000_000_000.0;
                lastTime = now;

                if (!gameOver) {
                    updatePhysics(dt);
                }

                render(gc);

                if (gameOver) {
                    this.stop();
                    showGameOverOverlay();
                }
            }
        };
        gameTimer.start();
    }

    private void updatePhysics(double dt) {
        score += (int)(dt * 100);
        speed += dt * 5; // Gradually increases speed!

        // Smooth Lane Transition
        targetX = laneX[currentLane];
        playerX += (targetX - playerX) * 15 * dt;

        // Jump Physics
        if (isJumping) {
            playerY += playerVY * dt;
            playerVY += 1500 * dt; // Gravity
            if (playerY >= playerBaseY) {
                playerY = playerBaseY;
                isJumping = false;
                playerVY = 0;
            }
        }

        // Slide Physics
        if (isSliding) {
            slideTimer -= dt;
            if (slideTimer <= 0) isSliding = false;
        }

        // Spawn Entities (Obstacles & Coins)
        spawnTimer += dt;
        if (spawnTimer >= 1.1 - Math.min(0.5, speed / 2000)) {
            spawnTimer = 0;
            int lane = rnd.nextInt(3);
            boolean isCoinPattern = rnd.nextDouble() < 0.4;

            if (isCoinPattern) {
                for (int i = 0; i < 4; i++) {
                    entities.add(new Entity(lane, 1000 + i * 80, null, true));
                }
            } else {
                ObstacleType type = ObstacleType.values()[rnd.nextInt(ObstacleType.values().length)];
                entities.add(new Entity(lane, 1000, type, false));
            }
        }

        // Move Entities Towards Screen
        List<Entity> toRemove = new ArrayList<>();
        for (Entity ent : entities) {
            ent.z -= speed * dt;

            // Hit Detection (When obstacle reaches player's depth z <= 50)
            if (ent.z <= 50 && ent.z >= -30 && ent.lane == currentLane) {
                if (ent.isCoin) {
                    if (!ent.collected) {
                        ent.collected = true;
                        coinsCollected++;
                        score += 50;
                        playSound(1200, 25);
                        for (int i = 0; i < 8; i++) {
                            particles.add(new Particle(playerX, playerY - 20, Color.GOLD));
                        }
                    }
                } else { // Collision with Obstacle
                    boolean hit = false;
                    if (ent.type == ObstacleType.LOW_BARRIER && !isJumping) hit = true;
                    if (ent.type == ObstacleType.HIGH_BARRIER && !isSliding) hit = true;
                    if (ent.type == ObstacleType.TRAIN && (playerY > playerBaseY - 60)) hit = true;

                    if (hit) {
                        gameOver = true;
                        playSound(150, 200);
                    }
                }
            }

            if (ent.z < -100) toRemove.add(ent);
        }
        entities.removeAll(toRemove);

        // Update Particles
        List<Particle> pRem = new ArrayList<>();
        for (Particle p : particles) {
            p.x += p.vx * dt; p.y += p.vy * dt;
            p.life += dt;
            if (p.life >= p.maxLife) pRem.add(p);
        }
        particles.removeAll(pRem);
    }

    private void render(GraphicsContext gc) {
        // Sky & Ground Background
        gc.setFill(Color.web("#050518"));
        gc.fillRect(0, 0, WIDTH, horizonY);
        gc.setFill(Color.web("#0b0b26"));
        gc.fillRect(0, horizonY, WIDTH, HEIGHT - horizonY);

        // 3D Perspective Railway Tracks
        gc.setStroke(Color.web("#00ffcc"));
        gc.setLineWidth(2);
        
        // Left Track, Center Lines, Right Track
        gc.strokeLine(40, HEIGHT, 230, horizonY);
        gc.strokeLine(180, HEIGHT, 255, horizonY);
        gc.strokeLine(360, HEIGHT, 285, horizonY);
        gc.strokeLine(500, HEIGHT, 310, horizonY);

        // Draw Entities with Depth Perspective Scaling
        for (Entity ent : entities) {
            if (ent.collected) continue;

            double scale = 1.0 - (ent.z / 1000.0);
            if (scale < 0.1) continue;

            double drawY = horizonY + (playerBaseY - horizonY) * scale;
            double drawX = 270 + (laneX[ent.lane] - 270) * scale;
            double size = 50 * scale;

            if (ent.isCoin) {
                gc.setFill(Color.GOLD);
                gc.fillOval(drawX - size / 3, drawY - size / 2, size / 1.5, size / 1.5);
            } else {
                if (ent.type == ObstacleType.LOW_BARRIER) {
                    gc.setFill(Color.web("#ff0055"));
                    gc.fillRect(drawX - size / 1.2, drawY - size / 2, size * 1.6, size / 2);
                } else if (ent.type == ObstacleType.HIGH_BARRIER) {
                    gc.setFill(Color.web("#ffaa00"));
                    gc.fillRect(drawX - size / 1.2, drawY - size * 1.5, size * 1.6, size / 2);
                } else if (ent.type == ObstacleType.TRAIN) {
                    gc.setFill(Color.web("#aa00ff"));
                    gc.fillRect(drawX - size / 1.2, drawY - size * 1.8, size * 1.6, size * 1.8);
                }
            }
        }

        // Draw Player Character (With Jump & Slide animations)
        double pWidth = isSliding ? 45 : 36;
        double pHeight = isSliding ? 20 : 50;
        double drawPlayerY = isSliding ? playerY + 25 : playerY - 30;

        gc.setFill(Color.web("#00ff88"));
        gc.fillRoundRect(playerX - pWidth / 2, drawPlayerY, pWidth, pHeight, 10, 10);

        // Character Eyes / Visor
        gc.setFill(Color.CYAN);
        if (!isSliding) {
            gc.fillRect(playerX - 10, drawPlayerY + 8, 20, 8);
        }

        // Particle FX
        for (Particle p : particles) {
            gc.setFill(p.color);
            gc.fillOval(p.x, p.y, p.size, p.size);
        }

        // HUD Dashboard (Score & Coins)
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 18));
        gc.fillText("SCORE: " + score, 20, 35);
        gc.setFill(Color.GOLD);
        gc.fillText("🪙 COINS: " + coinsCollected, 20, 60);
    }

    private void showGameOverOverlay() {
        VBox box = new VBox(15);
        box.setAlignment(Pos.CENTER);
        box.setStyle("-fx-background-color: rgba(5,5,20,0.92); -fx-padding: 30;");

        Label title = new Label("💥 CRASHED!");
        title.setFont(Font.font("Impact", 45));
        title.setTextFill(Color.web("#ff0055"));

        Label scoreLbl = new Label("FINAL SCORE: " + score + " | COINS: " + coinsCollected);
        scoreLbl.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        scoreLbl.setTextFill(Color.WHITE);

        Button playAgain = new Button("🔄 RUN AGAIN");
        playAgain.setFont(Font.font("Segoe UI", FontWeight.BOLD, 16));
        playAgain.setStyle("-fx-background-color: #00ff88; -fx-text-fill: #000; -fx-padding: 12 25; -fx-background-radius: 8; -fx-cursor: hand;");

        DropShadow glow = new DropShadow();
        glow.setColor(Color.web("#00ff88"));
        glow.setRadius(15);
        playAgain.setEffect(glow);

        playAgain.setOnAction(e -> initGame());

        box.getChildren().addAll(title, scoreLbl, playAgain);
        root.getChildren().add(box);
    }

    // Audio Engine
    private void playSound(int freq, int durationMs) {
        new Thread(() -> {
            try {
                byte[] buf = new byte[durationMs * 8];
                for (int i = 0; i < buf.length; i++) {
                    double angle = i / (8000.0 / freq) * 2.0 * Math.PI;
                    buf[i] = (byte) (Math.sin(angle) * 100);
                }
                AudioFormat af = new AudioFormat(8000f, 8, 1, true, false);
                DataLine.Info info = new DataLine.Info(SourceDataLine.class, af);
                if (!AudioSystem.isLineSupported(info)) return;
                SourceDataLine sdl = (SourceDataLine) AudioSystem.getLine(info);
                sdl.open(af);
                sdl.start();
                sdl.write(buf, 0, buf.length);
                sdl.drain();
                sdl.close();
            } catch (Throwable ignored) {}
        }).start();
    }

    public static void main(String[] args) { launch(args); }
}