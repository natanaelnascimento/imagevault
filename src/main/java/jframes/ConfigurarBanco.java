package jframes;

import imagem.ImagemDAO;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.net.IDN;
import java.util.Arrays;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import org.postgresql.ds.PGSimpleDataSource;

final class ConfigurarBanco extends JPanel {
    record Selecionado(PGSimpleDataSource conexao, ImagemDAO imagens) {}

    private static final String[] MODOS_SSL = {"prefer", "require", "verify-ca", "verify-full", "disable"};
    private final JTextField servidor = new JTextField("localhost", 20);
    private final JTextField porta = new JTextField("5432");
    private final JTextField banco = new JTextField();
    private final JTextField usuario = new JTextField();
    private final JPasswordField senha = new JPasswordField();
    private final JComboBox<String> ssl = new JComboBox<>(MODOS_SSL);
    private final JTextField esquema = new JTextField("public");
    private final JTextField tabela = new JTextField();

    private ConfigurarBanco(Selecionado anterior) {
        super(new GridBagLayout());
        adicionar("Servidor", servidor, 0);
        adicionar("Porta", porta, 1);
        adicionar("Banco de dados", banco, 2);
        adicionar("Usuário", usuario, 3);
        adicionar("Senha", senha, 4);
        adicionar("Modo SSL", ssl, 5);
        adicionar("Esquema", esquema, 6);
        adicionar("Tabela", tabela, 7);

        if (anterior != null) {
            var conexao = anterior.conexao();
            servidor.setText(conexao.getServerNames()[0]);
            porta.setText(Integer.toString(conexao.getPortNumbers()[0]));
            banco.setText(conexao.getDatabaseName());
            usuario.setText(conexao.getUser());
            senha.setText(conexao.getPassword());
            ssl.setSelectedItem(conexao.getSslMode());
            var destino = anterior.imagens().tabela();
            esquema.setText(destino.esquema());
            tabela.setText(destino.nome());
        }
    }

    static Selecionado pedir(JFrame janela, Selecionado anterior) {
        ConfigurarBanco formulario = new ConfigurarBanco(anterior);
        try {
            String[] opcoes = {"Ler colunas", "Cancelar"};
            while (JOptionPane.showOptionDialog(janela, formulario, "Destino no PostgreSQL",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opcoes, opcoes[0]) == 0) {
                try {
                    PGSimpleDataSource conexao = formulario.fonte();
                    String esquema = formulario.esquema.getText();
                    String tabela = formulario.tabela.getText();
                    var dados = TarefaBanco.executar(janela, "Lendo as colunas da tabela...",
                            () -> ImagemDAO.lerTabela(conexao, esquema, tabela));
                    String coluna = selecionarColuna(janela, dados.colunasDeImagem(), anterior);
                    if (coluna != null) return new Selecionado(conexao, new ImagemDAO(conexao, dados, coluna));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(janela, ex.getMessage(), "Não foi possível usar o destino",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
            return null;
        } finally {
            formulario.senha.setText("");
        }
    }

    private static String selecionarColuna(JFrame janela, List<String> colunas, Selecionado anterior) {
        if (colunas.isEmpty()) {
            throw new IllegalArgumentException("A tabela precisa ter uma coluna bytea gravável para a imagem.");
        }
        if (colunas.size() == 1) return colunas.get(0);
        String padrao = anterior == null ? null : anterior.imagens().colunaImagem();
        return (String) JOptionPane.showInputDialog(janela, "Em qual coluna bytea você quer guardar a imagem?",
                "Coluna da imagem", JOptionPane.QUESTION_MESSAGE, null, colunas.toArray(),
                colunas.contains(padrao) ? padrao : colunas.get(0));
    }

    private PGSimpleDataSource fonte() {
        int numeroPorta;
        try {
            numeroPorta = Integer.parseInt(porta.getText().strip());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Informe uma porta entre 1 e 65535.");
        }
        if (numeroPorta < 1 || numeroPorta > 65535) {
            throw new IllegalArgumentException("Informe uma porta entre 1 e 65535.");
        }
        if (banco.getText().isBlank() || usuario.getText().isBlank()) {
            throw new IllegalArgumentException("Informe o nome do banco e o usuário.");
        }

        PGSimpleDataSource fonte = new PGSimpleDataSource();
        fonte.setServerNames(new String[] {endereco(servidor.getText().strip())});
        fonte.setPortNumbers(new int[] {numeroPorta});
        fonte.setDatabaseName(banco.getText());
        fonte.setUser(usuario.getText());
        fonte.setSslMode((String) ssl.getSelectedItem());
        fonte.setConnectTimeout(5);
        fonte.setSocketTimeout(30);
        char[] caracteres = senha.getPassword();
        try {
            fonte.setPassword(new String(caracteres));
        } finally {
            Arrays.fill(caracteres, '\0');
        }
        return fonte;
    }

    private static String endereco(String servidor) {
        String host = servidor;
        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }
        if (host.contains(":") && host.matches("[0-9a-fA-F:.]+(?:%[a-zA-Z0-9_.-]+)?")) {
            return "[" + host + "]";
        }
        try {
            host = IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES);
            if (!host.isBlank() && host.matches("[a-zA-Z0-9.-]+")) return host;
        } catch (IllegalArgumentException ignored) {
            // A mensagem abaixo também cobre servidor vazio.
        }
        throw new IllegalArgumentException("Informe um nome de servidor ou endereço IP válido.");
    }

    private void adicionar(String texto, java.awt.Component campo, int linha) {
        GridBagConstraints rotulo = new GridBagConstraints();
        rotulo.gridx = 0;
        rotulo.gridy = linha;
        rotulo.anchor = GridBagConstraints.LINE_START;
        rotulo.insets = new Insets(3, 2, 3, 12);
        JLabel label = new JLabel(texto);
        label.setLabelFor(campo);
        add(label, rotulo);

        GridBagConstraints valor = new GridBagConstraints();
        valor.gridx = 1;
        valor.gridy = linha;
        valor.weightx = 1;
        valor.fill = GridBagConstraints.HORIZONTAL;
        valor.insets = new Insets(3, 2, 3, 2);
        add(campo, valor);
    }
}
