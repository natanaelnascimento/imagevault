package jframes;

import imagem.ImagemDAO;
import java.awt.BorderLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

public final class SessaoBanco {
    private static final String ROTULO = "imagevault.destination";
    private ConfigurarBanco.Selecionado selecionado;

    ImagemDAO atual() {
        return selecionado == null ? null : selecionado.imagens();
    }

    ImagemDAO obter(JFrame janela) {
        if (selecionado == null && !configurar(janela)) {
            return null;
        }
        return atual();
    }

    private boolean configurar(JFrame janela) {
        ConfigurarBanco.Selecionado novo = ConfigurarBanco.pedir(janela, selecionado);
        if (novo == null) {
            return false;
        }
        selecionado = novo;
        JLabel local = (JLabel) janela.getRootPane().getClientProperty(ROTULO);
        local.setText(rotulo());
        return true;
    }

    void adicionarRodape(JFrame janela, Runnable aoAlterar) {
        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(janela.getContentPane(), BorderLayout.CENTER);

        JPanel rodape = new JPanel(new BorderLayout(12, 0));
        rodape.setBorder(new EmptyBorder(8, 12, 8, 12));
        JLabel destino = new JLabel(rotulo());
        janela.getRootPane().putClientProperty(ROTULO, destino);
        rodape.add(destino, BorderLayout.CENTER);

        JButton configurar = new JButton("Configurar banco…");
        configurar.addActionListener(evento -> {
            if (configurar(janela)) aoAlterar.run();
        });
        rodape.add(configurar, BorderLayout.EAST);
        raiz.add(rodape, BorderLayout.SOUTH);
        janela.setContentPane(raiz);
        janela.pack();
    }

    private String rotulo() {
        if (selecionado == null) {
            return "Destino PostgreSQL pendente";
        }
        var fonte = selecionado.conexao();
        return fonte.getDatabaseName() + " em " + fonte.getServerNames()[0] + ":" + fonte.getPortNumbers()[0]
                + " · " + selecionado.imagens().rotulo();
    }
}
