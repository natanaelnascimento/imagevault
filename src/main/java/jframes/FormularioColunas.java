package jframes;

import imagem.ImagemDAO.Coluna;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

final class FormularioColunas extends JPanel {
    private enum Modo {
        VALOR("Valor"), PADRAO("Padrão"), MANTER("Manter"), NULO("Nulo");

        private final String rotulo;

        Modo(String rotulo) {
            this.rotulo = rotulo;
        }

        @Override
        public String toString() {
            return rotulo;
        }
    }

    private record Editor(Coluna coluna, JComboBox<Modo> modo, Supplier<String> ler) {}

    private final List<Editor> editores = new ArrayList<>();

    FormularioColunas(List<Coluna> colunas, Map<String, String> valores, boolean atualizacao) {
        super(new GridBagLayout());
        if (colunas.isEmpty()) {
            add(new JLabel("A tabela não tem outros campos editáveis."));
            return;
        }

        int linha = 0;
        for (Coluna coluna : colunas) {
            adicionarColuna(coluna, valores.get(coluna.nome()), atualizacao, linha++);
        }
        GridBagConstraints espaco = restricao(0, linha);
        espaco.weighty = 1;
        add(new JPanel(), espaco);
    }

    Map<String, String> valores() {
        Map<String, String> dados = new LinkedHashMap<>();
        for (Editor editor : editores) {
            Modo modo = (Modo) editor.modo().getSelectedItem();
            if (modo == Modo.VALOR) {
                dados.put(editor.coluna().nome(), editor.ler().get());
            } else if (modo == Modo.NULO) {
                dados.put(editor.coluna().nome(), null);
            }
        }
        return dados;
    }

    private void adicionarColuna(Coluna coluna, String valorAtual, boolean atualizacao, int linha) {
        List<Modo> escolhas = new ArrayList<>();
        if (atualizacao) {
            escolhas.add(Modo.MANTER);
        } else if (!coluna.obrigatoria()) {
            escolhas.add(Modo.PADRAO);
        }
        escolhas.add(Modo.VALOR);
        if (coluna.aceitaNulo()) escolhas.add(Modo.NULO);
        JComboBox<Modo> modo = new JComboBox<>(escolhas.toArray(Modo[]::new));

        JComponent entrada;
        Component componenteCampo;
        Supplier<String> ler;
        if ("bool".equals(coluna.tipo())) {
            JComboBox<String> campo = new JComboBox<>(new String[]{"Sim", "Não"});
            campo.setSelectedIndex("true".equals(valorAtual) ? 0 : 1);
            entrada = campo;
            componenteCampo = campo;
            ler = () -> campo.getSelectedIndex() == 0 ? "true" : "false";
        } else if (List.of("text", "json", "jsonb", "xml").contains(coluna.tipo())) {
            JTextArea campo = new JTextArea(valorAtual, 2, 20);
            campo.setLineWrap(true);
            campo.setWrapStyleWord(true);
            entrada = new JScrollPane(campo);
            componenteCampo = campo;
            ler = campo::getText;
        } else {
            JTextField campo = new JTextField(valorAtual, 20);
            entrada = campo;
            componenteCampo = campo;
            ler = campo::getText;
        }

        String titulo = coluna.nome() + " (" + coluna.tipo() + ")";
        if (!atualizacao && coluna.obrigatoria()) titulo += " *";
        JLabel rotulo = new JLabel(titulo);
        rotulo.putClientProperty("html.disable", true);
        rotulo.setLabelFor(componenteCampo);
        add(rotulo, restricao(0, linha));

        GridBagConstraints largura = restricao(1, linha);
        largura.weightx = 1;
        largura.fill = GridBagConstraints.HORIZONTAL;
        add(entrada, largura);
        add(modo, restricao(2, linha));

        Runnable ativarEntrada = () -> componenteCampo.setEnabled(modo.getSelectedItem() == Modo.VALOR);
        modo.addActionListener(evento -> ativarEntrada.run());
        ativarEntrada.run();
        editores.add(new Editor(coluna, modo, ler));
    }

    private static GridBagConstraints restricao(int coluna, int linha) {
        GridBagConstraints item = new GridBagConstraints();
        item.gridx = coluna;
        item.gridy = linha;
        item.anchor = GridBagConstraints.FIRST_LINE_START;
        item.insets = new Insets(4, 8, 4, 8);
        return item;
    }
}
