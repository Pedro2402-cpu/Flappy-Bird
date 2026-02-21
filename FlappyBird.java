import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import javax.swing.*;


public class FlappyBird extends JPanel implements ActionListener {

    int LarguraBorda = 360;
    int AlturaBorda = 640;

    // Imagens
    Image birdImage;
    Image backgroundImage;
    Image bottomPipeImage;
    Image topPipeImage;

    // Bird
    int birdX = LarguraBorda / 8;
    int birdY = AlturaBorda / 2;
    int birdWidth = 34;
    int birdHeight = 24;

    class Bird {
        int x = birdX;
        int y = birdY;
        int width = birdWidth;
        int height = birdHeight;
        Image img;

        Bird(Image image) {
            this.img = image;
        }
    }

    // Pipes
    ArrayList<Pipe> pipes = new ArrayList<>();

    int PipeWidth = 64;
    int PipeHeight = 512;

    class Pipe {
        int x;
        int y;
        int width = PipeWidth;
        int height = PipeHeight;
        Image img;
        boolean passed = false;

        Pipe(Image img, int x, int y) {
            this.img = img;
            this.x = x;
            this.y = y;
        }
    }

    // Game Logic
    Bird bird;
    int VelocityX = -4;
    int VelocityY = 0;
    int gravity = 1;

    Timer gameLoop;
    Timer placePipesTimer;

    boolean GameOver = false;

    double counter = 0;

    // Debug toggle
    boolean debug = true;

    FlappyBird() {

        setPreferredSize(new Dimension(LarguraBorda, AlturaBorda));

        // Carregar imagens (se der NullPointer, verifique caminhos)
        try {
            backgroundImage = new ImageIcon(getClass().getResource("flappybirdbg.png")).getImage();
            birdImage = new ImageIcon(getClass().getResource("flappybird.png")).getImage();
            topPipeImage = new ImageIcon(getClass().getResource("toppipe.png")).getImage();
            bottomPipeImage = new ImageIcon(getClass().getResource("bottompipe.png")).getImage();
        } catch (Exception ex) {
            System.out.println("WARNING: problema carregando imagens: " + ex);
            // continua com imagens nulas (apenas para debug)
        }

        bird = new Bird(birdImage);

        // Inicializa pipes (garantia)
        pipes = new ArrayList<>();

        // Key Bindings em vez de KeyListener (mais robusto)
        setupKeyBindings();

        // Garantir que, assim que o painel for exibido, ele pegue foco de entrada
        SwingUtilities.invokeLater(() -> {
            requestFocusInWindow();
            if (debug) System.out.println("requestFocusInWindow() chamado");
        });

        // Timers
        placePipesTimer = new Timer(1500, e -> placePipes());
        placePipesTimer.start();

        gameLoop = new Timer(1000 / 60, this);
        gameLoop.start();

        if (debug) System.out.println("FlappyBird iniciado: birdY=" + birdY + " VelocityY=" + VelocityY);
    }

    private void setupKeyBindings() {
        // InputMap/ActionMap para detectar espaço (quando o painel estiver em qualquer condição dentro da janela)
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0, false), "spacePressed");

am.put("spacePressed", new AbstractAction() {
    @Override
    public void actionPerformed(ActionEvent e) {
        
        // Sempre pula
        jump();

        // Se o jogo estiver acabado, reinicia
        if (GameOver) {

            bird.x = birdX;
            bird.y = birdY;

            pipes.clear();
            counter = 0;

            GameOver = false;

            placePipesTimer.start();
            gameLoop.start();
        }
    }
});

        // opcional: também adiciona pulo com clique do mouse
        this.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                jump();
            }
        });
    }

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        draw(g);
    }

    public void placePipes() {
        int randomY = (int) (Math.random() * -300);
        pipes.add(new Pipe(topPipeImage, LarguraBorda, randomY));
        pipes.add(new Pipe(bottomPipeImage, LarguraBorda, randomY + PipeHeight + 150));
        if (debug) System.out.println("placePipes() called — total pipes: " + pipes.size());
    }

    public void draw(Graphics g) {
        // background (aceita null image)
        if (backgroundImage != null) {
            g.drawImage(backgroundImage, 0, 0, LarguraBorda, AlturaBorda, null);
        } else {
            g.setColor(Color.cyan);
            g.fillRect(0, 0, LarguraBorda, AlturaBorda);
        }

        // Bird
        if (bird.img != null) {
            g.drawImage(bird.img, bird.x, bird.y, bird.width, bird.height, null);
        } else {
            g.setColor(Color.red);
            g.fillOval(bird.x, bird.y, bird.width, bird.height);
        }

        // Pipes
        g.setColor(Color.green);
        for (Pipe pipe : pipes) {
            if (pipe.img != null) {
                g.drawImage(pipe.img, pipe.x, pipe.y, pipe.width, pipe.height, null);
            } else {
                g.fillRect(pipe.x, pipe.y, pipe.width, pipe.height);
            }
        }

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.drawString("Score: " +(int)counter, 10, 20);
    }

    public void move() {

        // Gravidade
        VelocityY += gravity;
        bird.y += VelocityY;

        if (debug) {
            // print com moderação, só a cada X frames seria ideal; por simplicidade mostramos.
            System.out.println(String.format("move() bird.y=%d VelocityY=%d", bird.y, VelocityY));
        }

        // Limite superior
        if (bird.y < 0) {
            bird.y = 0;
            VelocityY = 0;
        }

        // Move pipes
        for (Pipe pipe : pipes) {
            pipe.x += VelocityX;

            if (!pipe.passed && bird.x > pipe.x + pipe.width) {
                pipe.passed = true;
                counter += 0.5;
            }

            if (collision(bird, pipe)) {
                GameOver = true;
            }
        }

        // Remover pipes fora da tela (limpeza)
        pipes.removeIf(p -> (p.x + p.width) < 0);

        if (bird.y > AlturaBorda) {
            GameOver = true;
        }
    }

    public void jump() {
        // debug: ver se o pulo está sendo chamado
        VelocityY = -12;
        if (debug) System.out.println("jump() chamado — VelocityY set to " + VelocityY);
    }

    // Método que verifica se o pássaro (a) está colidindo com um pipe (b)
    public boolean collision(Bird a, Pipe b) {

    // Retorna true SE todas as condições de colisão forem verdadeiras.
    // Isso usa o princípio de "Axis-Aligned Bounding Box" (AABB):
    // Dois retângulos colidem se suas áreas se sobrepõem.

    return 
        a.x < b.x + b.width &&       // Lado esquerdo do pássaro passa do lado direito do pipe
        a.x + a.width > b.x &&       // Lado direito do pássaro passa do lado esquerdo do pipe
        a.y < b.y + b.height &&      // Parte de cima do pássaro está acima da parte de baixo do pipe
        a.y + a.height > b.y;        // Parte de baixo do pássaro está abaixo da parte de cima do pipe
}

    @Override
    public void actionPerformed(ActionEvent e) {
        move();
        repaint();

        if (GameOver) {
            JOptionPane.showMessageDialog(null, "Perdeu mané");
            JOptionPane.showMessageDialog(null, "Você fez " + counter + " pontos");
            gameLoop.stop();
            placePipesTimer.stop();
        }
    }
}
