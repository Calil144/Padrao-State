import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

public class DroneGame extends JPanel {

    private final Drone drone = new Drone(this);
    private final int tamanho = 55;

    public DroneGame() {
        setPreferredSize(new Dimension(10 * tamanho, 8 * tamanho + 50));
        setFocusable(true);

        // Controles do teclado
        configurarTecla("UP", "cima", () -> drone.comando("CIMA"));
        configurarTecla("DOWN", "baixo", () -> drone.comando("BAIXO"));
        configurarTecla("LEFT", "esquerda", () -> drone.comando("ESQUERDA"));
        configurarTecla("RIGHT", "direita", () -> drone.comando("DIREITA"));
        configurarTecla("P", "pousar-decolar", () -> drone.comando("POUSAR"));
        configurarTecla("E", "acao", () -> drone.comando("ACAO"));
        configurarTecla("ESCAPE", "sair", () -> System.exit(0));
    }

    private void configurarTecla(String tecla, String nome, Runnable acao) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(
                KeyStroke.getKeyStroke("pressed " + tecla), nome);
        getActionMap().put(nome, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                acao.run();
                repaint();
            }
        });
    }

    void finalizarMissao() {
        Window janela = SwingUtilities.getWindowAncestor(this);
        if (janela != null) {
            janela.dispose();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 10; x++) {
                g.setColor(new Color(220, 240, 210));
                g.fillRect(x * tamanho, y * tamanho, tamanho, tamanho);
                g.setColor(Color.GRAY);
                g.drawRect(x * tamanho, y * tamanho, tamanho, tamanho);
            }
        }

        // Estação de recarga
        g.setColor(Color.CYAN);
        g.fillRect(0, 0, tamanho, tamanho);
        g.setColor(Color.BLACK);
        g.drawString("EST", 12, 30);

        // Árvores
        for (Posicao p : drone.arvores) {
            g.setColor(new Color(30, 110, 40));
            g.fillOval(p.x * tamanho + 5, p.y * tamanho + 5,
                    tamanho - 10, tamanho - 10);
        }

        // Pacote
        if (!drone.pacoteColetado) {
            g.setColor(Color.ORANGE);
            g.fillRect(drone.pacote.x * tamanho + 12,
                    drone.pacote.y * tamanho + 12, 30, 30);
        }

        // Drone
        g.setColor(Color.RED);
        boolean voando = drone.estado instanceof Voando
                || drone.estado instanceof BateriaBaixa;
        int diametroDrone = voando ? 35 : 18;
        int droneX = drone.x * tamanho + (tamanho - diametroDrone) / 2;
        int droneY = drone.y * tamanho + (tamanho - diametroDrone) / 2;
        g.fillOval(droneX, droneY, diametroDrone, diametroDrone);

        g.setColor(Color.BLACK);
        g.drawString("Drone", drone.x * tamanho + 5, droneY - 2);

        int linha = 8 * tamanho;
        g.drawString("Estado: " + drone.estado.getNome()
                        + " | Bateria: " + drone.bateria + "%"
                        + " | Pacote: " + (drone.pacoteColetado ? "Coletado" : "Pendente"),
                5, linha + 20);

        if (drone.pacoteColetado && drone.x == 0
                && drone.y == 0 && drone.estado instanceof Repouso) {
            g.setColor(new Color(0, 120, 0));
            g.drawString("MISSÃO CONCLUÍDA!", 5, linha + 40);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame janela = new JFrame("Simulador de Drone - State");
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setContentPane(new DroneGame());
            janela.pack();
            janela.setResizable(false);
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }
}

// POSIÇÃO NA GRADE

class Posicao {
    int x, y;

    Posicao(int x, int y) {
        this.x = x;
        this.y = y;
    }

    @Override
    public boolean equals(Object obj) {
        if (!(obj instanceof Posicao)) return false;
        Posicao p = (Posicao) obj;
        return x == p.x && y == p.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }
}

// CONTRATO DO PADRÃO STATE

interface EstadoDrone {
    void executar(Drone drone, String comando);
    String getNome();

    default void entrar(Drone drone) {
    }
}

// CONTEXTO: DRONE

class Drone {
    int x = 0, y = 0;
    int bateria = 100;
    int movimentosDesdeConsumo = 0;

    boolean pacoteColetado = false;

    final Posicao pacote = new Posicao(8, 6);

    final java.util.List<Posicao> arvores = Arrays.asList(
            new Posicao(2, 0),
            new Posicao(2, 1),
            new Posicao(2, 2),
            new Posicao(4, 2),
            new Posicao(5, 2),
            new Posicao(6, 4),
            new Posicao(6, 5),
            new Posicao(3, 5),
            new Posicao(3, 6)
    );

    EstadoDrone estado;
    DroneGame tela;

    Drone(DroneGame tela) {
        this.tela = tela;
        estado = new Repouso();
    }

    void comando(String comando) {
        estado.executar(this, comando);
        tela.repaint();
    }

    void mudarEstado(EstadoDrone novoEstado) {
        estado = novoEstado;
        System.out.println("Estado atual: " + estado.getNome());
        estado.entrar(this);
    }

    boolean livre(int nx, int ny) {
        if (nx < 0 || nx >= 10 || ny < 0 || ny >= 8) {
            return false;
        }

        for (Posicao arvore : arvores) {
            if (arvore.x == nx && arvore.y == ny) {
                return false;
            }
        }

        return true;
    }

    void mover(int dx, int dy) {
        int nx = x + dx;
        int ny = y + dy;

        if (livre(nx, ny)) {
            x = nx;
            y = ny;

            movimentosDesdeConsumo++;
            if (movimentosDesdeConsumo == 2) {
                bateria = Math.max(0, bateria - 5);
                movimentosDesdeConsumo = 0;
            }
        } else {
            System.out.println("Movimento bloqueado!");
        }

        if (bateria <= 10) {
            mudarEstado(new BateriaBaixa());
        }
    }

    void pousar() {
        if (x == 0 && y == 0) {
            if (pacoteColetado) {
                System.out.println("Missão concluída!");
                tela.finalizarMissao();
                return;
            }
            mudarEstado(new Carregando());
        } else {
            mudarEstado(new Repouso());
        }
    }

    void coletarPacote() {
        if (x == pacote.x && y == pacote.y && !pacoteColetado) {
            pacoteColetado = true;
            System.out.println("Pacote coletado!");
        } else {
            System.out.println("Não há pacote nesta posição.");
        }
    }

    // BFS
    java.util.List<Posicao> menorRota() {
        Queue<Posicao> fila = new LinkedList<>();
        Map<Posicao, Posicao> anterior = new HashMap<>();

        Posicao inicio = new Posicao(x, y);
        Posicao destino = new Posicao(0, 0);

        fila.add(inicio);
        anterior.put(inicio, null);

        int[][] direcoes = {
                {0, -1}, {0, 1}, {-1, 0}, {1, 0}
        };

        while (!fila.isEmpty()) {
            Posicao atual = fila.poll();

            if (atual.equals(destino)) {
                break;
            }

            for (int[] d : direcoes) {
                int nx = atual.x + d[0];
                int ny = atual.y + d[1];

                Posicao proxima = new Posicao(nx, ny);

                if (livre(nx, ny) && !anterior.containsKey(proxima)) {
                    anterior.put(proxima, atual);
                    fila.add(proxima);
                }
            }
        }

        if (!anterior.containsKey(destino)) {
            return Collections.emptyList();
        }

        java.util.List<Posicao> rota = new ArrayList<>();
        Posicao atual = destino;

        while (atual != null) {
            rota.add(atual);
            atual = anterior.get(atual);
        }

        Collections.reverse(rota);
        return rota;
    }
}

// ESTADO 1: REPOUSO

class Repouso implements EstadoDrone {

    @Override
    public void executar(Drone d, String comando) {
        switch (comando) {
            case "CIMA":
            case "BAIXO":
            case "ESQUERDA":
            case "DIREITA":
                break;

            case "POUSAR":
                d.mudarEstado(new Voando());
                break;

            case "ACAO":
                d.coletarPacote();
                break;

        }
    }

    @Override
    public String getNome() {
        return "Repouso";
    }
}

// ESTADO 2: VOANDO

class Voando implements EstadoDrone {

    @Override
    public void executar(Drone d, String comando) {
        switch (comando) {
            case "CIMA":
                d.mover(0, -1);
                break;

            case "BAIXO":
                d.mover(0, 1);
                break;

            case "ESQUERDA":
                d.mover(-1, 0);
                break;

            case "DIREITA":
                d.mover(1, 0);
                break;

            case "POUSAR":
                d.pousar();
                break;
        }
    }

    @Override
    public String getNome() {
        return "Voando";
    }
}

// ESTADO 3: CARREGANDO

class Carregando implements EstadoDrone {

    @Override
    public void entrar(Drone d) {
        System.out.println("Recarregando bateria...");
        d.bateria = 100;
        d.movimentosDesdeConsumo = 0;

        d.mudarEstado(new Repouso());
    }

    @Override
    public void executar(Drone d, String comando) {}

    @Override
    public String getNome() {
        return "Carregando";
    }
}

// ESTADO 4: BATERIA BAIXA

class BateriaBaixa implements EstadoDrone {

    @Override
    public void entrar(Drone d) {
        System.out.println("Bateria crítica! Retornando à estação...");

        java.util.List<Posicao> rota = d.menorRota();

        if (!rota.isEmpty()) {
            final int[] proximoPasso = {1};
            javax.swing.Timer timer = new javax.swing.Timer(220, evento -> {
                if (proximoPasso[0] < rota.size()) {
                    Posicao p = rota.get(proximoPasso[0]++);
                    d.x = p.x;
                    d.y = p.y;
                    d.tela.repaint();
                } else {
                    ((javax.swing.Timer) evento.getSource()).stop();
                    d.pousar();
                    d.tela.repaint();
                }
            });
            timer.setInitialDelay(0);
            timer.start();
        }
    }

    @Override
    public void executar(Drone d, String comando) {
        // Ignora os comandos do jogador.
    }

    @Override
    public String getNome() {
        return "BateriaBaixa";
    }
}
