package imagem;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import javax.sql.DataSource;

public final class ImagemDAO {

    public record Coluna(String nome, String tipo, boolean aceitaNulo, boolean temPadrao, boolean automatica) {
        public boolean binaria() {
            return "bytea".equals(tipo);
        }

        public boolean obrigatoria() {
            return !aceitaNulo && !temPadrao;
        }
    }

    public record Tabela(String esquema, String nome, List<Coluna> colunas, List<String> chaves) {
        public Tabela {
            colunas = List.copyOf(colunas);
            chaves = List.copyOf(chaves);
        }

        public List<String> colunasDeImagem() {
            return colunas.stream().filter(Coluna::binaria).filter(c -> !c.automatica()).map(Coluna::nome).toList();
        }
    }

    public record Registro(BufferedImage imagem, Map<String, String> valores, List<String> chave) {
        public Registro {
            valores = Collections.unmodifiableMap(new LinkedHashMap<>(valores));
            chave = List.copyOf(chave);
        }

        public String informacoes() {
            return valores.entrySet().stream()
                    .map(c -> c.getKey() + ": " + (c.getValue() == null ? "NULO" : c.getValue()))
                    .collect(Collectors.joining("\n"));
        }
    }

    private final DataSource fonte;
    private final Tabela tabela;
    private final String colunaImagem;

    public ImagemDAO(DataSource fonte, Tabela tabela, String colunaImagem) {
        if (!tabela.colunasDeImagem().contains(colunaImagem)) {
            throw new IllegalArgumentException("Selecione uma coluna bytea gravável para a imagem.");
        }
        this.fonte = fonte;
        this.tabela = tabela;
        this.colunaImagem = colunaImagem;
    }

    public static Tabela lerTabela(DataSource fonte, String esquema, String tabela) throws SQLException {
        if (esquema.isBlank() || tabela.isBlank()) {
            throw new IllegalArgumentException("Informe o esquema e a tabela.");
        }
        List<Coluna> colunas = new ArrayList<>();
        List<String> chaves = new ArrayList<>();
        try (Connection conexao = fonte.getConnection()) {
            DatabaseMetaData metadados = conexao.getMetaData();
            String escape = metadados.getSearchStringEscape();
            try (ResultSet linhas = metadados.getColumns(conexao.getCatalog(),
                    padraoExato(esquema, escape), padraoExato(tabela, escape), null)) {
                while (linhas.next()) {
                    if (!esquema.equals(linhas.getString("TABLE_SCHEM"))
                            || !tabela.equals(linhas.getString("TABLE_NAME"))) {
                        continue;
                    }
                    boolean automatica = "YES".equals(linhas.getString("IS_AUTOINCREMENT"))
                            || "YES".equals(linhas.getString("IS_GENERATEDCOLUMN"));
                    colunas.add(new Coluna(linhas.getString("COLUMN_NAME"), linhas.getString("TYPE_NAME"),
                            linhas.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls,
                            linhas.getString("COLUMN_DEF") != null, automatica));
                }
            }
            if (colunas.isEmpty()) {
                throw new SQLException("Tabela não encontrada ou sem acesso: " + esquema + "." + tabela);
            }
            try (ResultSet linhas = metadados.getPrimaryKeys(conexao.getCatalog(), esquema, tabela)) {
                while (linhas.next()) {
                    chaves.add(linhas.getString("COLUMN_NAME"));
                }
            }
        }
        return new Tabela(esquema, tabela, colunas, chaves);
    }

    public Tabela tabela() {
        return tabela;
    }

    public String colunaImagem() {
        return colunaImagem;
    }

    public String rotulo() {
        return tabela.esquema() + "." + tabela.nome() + " → " + colunaImagem;
    }

    public List<Coluna> camposEditaveis(boolean atualizacao) {
        return tabela.colunas().stream()
                .filter(c -> !c.automatica() && !colunaImagem.equals(c.nome()))
                .filter(c -> !atualizacao || !tabela.chaves().contains(c.nome())).toList();
    }

    public boolean podeAtualizar() {
        return !tabela.chaves().isEmpty();
    }

    public void inserirImagem(BufferedImage imagem, Map<String, String> campos) throws SQLException, IOException {
        Map<String, Object> valores = prepararValores(imagem, campos, false);
        String colunas = String.join(", ", valores.keySet());
        String parametros = String.join(", ", Collections.nCopies(valores.size(), "?"));
        String sql = "INSERT INTO " + tabelaSql() + " (" + colunas + ") VALUES (" + parametros + ")";
        try (Connection conexao = fonte.getConnection(); PreparedStatement comando = conexao.prepareStatement(sql)) {
            vincular(comando, valores.values());
            comando.executeUpdate();
        }
    }

    public Optional<Registro> buscar(String texto) throws SQLException, IOException {
        List<Coluna> dados = tabela.colunas().stream().filter(c -> !colunaImagem.equals(c.nome())).toList();
        List<String> selecao = new ArrayList<>();
        selecao.add(citar(colunaImagem));
        for (Coluna coluna : dados) {
            selecao.add("CAST(" + citar(coluna.nome()) + " AS text)");
        }

        List<String> condicoes = new ArrayList<>();
        String sql = "SELECT " + String.join(", ", selecao) + " FROM " + tabelaSql()
                + " WHERE " + citar(colunaImagem) + " IS NOT NULL";
        if (!texto.isBlank()) {
            for (Coluna coluna : dados) {
                if (!coluna.binaria()) {
                    condicoes.add("strpos(lower(CAST(" + citar(coluna.nome()) + " AS text)), lower(?)) > 0");
                }
            }
            if (condicoes.isEmpty()) {
                throw new SQLException("Deixe a busca vazia para visualizar uma imagem desta tabela.");
            }
            sql += " AND (" + String.join(" OR ", condicoes) + ")";
        }
        if (podeAtualizar()) {
            sql += " ORDER BY " + tabela.chaves().stream().map(ImagemDAO::citar).collect(Collectors.joining(", "));
        }
        sql += " LIMIT 1";
        try (Connection conexao = fonte.getConnection(); PreparedStatement comando = conexao.prepareStatement(sql)) {
            for (int i = 1; i <= condicoes.size(); i++) {
                comando.setString(i, texto);
            }
            try (ResultSet resultado = comando.executeQuery()) {
                if (!resultado.next()) return Optional.empty();
                byte[] bytes = resultado.getBytes(1);
                BufferedImage imagem = ImageIO.read(new ByteArrayInputStream(bytes));
                if (imagem == null) {
                    throw new IOException("O registro encontrado não contém uma imagem reconhecida.");
                }
                Map<String, String> valores = new LinkedHashMap<>();
                for (int i = 0; i < dados.size(); i++) {
                    valores.put(dados.get(i).nome(), resultado.getString(i + 2));
                }
                List<String> chave = tabela.chaves().stream().map(nome -> nome.equals(colunaImagem)
                        ? "\\x" + HexFormat.of().formatHex(bytes) : valores.get(nome)).toList();
                return Optional.of(new Registro(imagem, valores, chave));
            }
        }
    }

    public void atualizarImagem(Registro registro, BufferedImage imagem, Map<String, String> campos)
            throws SQLException, IOException {
        if (!podeAtualizar() || registro.chave().size() != tabela.chaves().size()) {
            throw new SQLException("Selecione um registro de uma tabela com chave primária.");
        }
        Map<String, Object> valores = prepararValores(imagem, campos, true);
        if (valores.isEmpty()) {
            throw new SQLException("Selecione outra imagem ou altere um campo da tabela.");
        }
        String camposSql = String.join(" = ?, ", valores.keySet()) + " = ?";
        String filtro = tabela.chaves().stream().map(c -> citar(c) + " = ?").collect(Collectors.joining(" AND "));
        String sql = "UPDATE " + tabelaSql() + " SET " + camposSql + " WHERE " + filtro;
        try (Connection conexao = fonte.getConnection(); PreparedStatement comando = conexao.prepareStatement(sql)) {
            conexao.setAutoCommit(false);
            int indice = vincular(comando, valores.values());
            for (String valor : registro.chave()) {
                comando.setObject(indice++, valor, Types.OTHER);
            }
            if (comando.executeUpdate() != 1) {
                conexao.rollback();
                throw new SQLException("O registro selecionado não pôde ser identificado para atualização.");
            }
            conexao.commit();
        }
    }

    private Map<String, Object> prepararValores(BufferedImage imagem, Map<String, String> campos, boolean atualizacao)
            throws SQLException, IOException {
        Map<String, Object> valores = new LinkedHashMap<>();
        if (imagem != null || !atualizacao) {
            valores.put(citar(colunaImagem), jpeg(imagem));
        }
        List<Coluna> editaveis = camposEditaveis(atualizacao);
        for (String nome : campos.keySet()) {
            if (editaveis.stream().noneMatch(c -> nome.equals(c.nome()))) {
                throw new SQLException("A coluna \"" + nome + "\" não pode ser preenchida nesta operação.");
            }
        }
        for (Coluna coluna : editaveis) {
            if (campos.containsKey(coluna.nome())) {
                String valor = campos.get(coluna.nome());
                if (valor == null && !coluna.aceitaNulo()) {
                    throw new SQLException("A coluna \"" + coluna.nome() + "\" exige um valor.");
                }
                valores.put(citar(coluna.nome()), valor);
            } else if (!atualizacao && coluna.obrigatoria()) {
                throw new SQLException("Preencha a coluna \"" + coluna.nome() + "\".");
            }
        }
        return valores;
    }

    private static byte[] jpeg(BufferedImage imagem) throws IOException {
        if (imagem == null) throw new IOException("Selecione um arquivo de imagem.");
        BufferedImage rgb = new BufferedImage(imagem.getWidth(), imagem.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D grafico = rgb.createGraphics();
        try {
            grafico.setColor(Color.WHITE);
            grafico.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            grafico.drawImage(imagem, 0, 0, null);
        } finally {
            grafico.dispose();
        }
        var bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(rgb, "jpg", bytes)) {
            throw new IOException("Não foi possível converter a imagem para JPEG.");
        }
        return bytes.toByteArray();
    }

    private static String padraoExato(String nome, String escape) {
        return nome.replace(escape, escape + escape).replace("_", escape + "_").replace("%", escape + "%");
    }

    private String tabelaSql() {
        return citar(tabela.esquema()) + "." + citar(tabela.nome());
    }

    private static String citar(String identificador) {
        return "\"" + identificador.replace("\"", "\"\"") + "\"";
    }

    private static int vincular(PreparedStatement comando, Iterable<?> valores) throws SQLException {
        int indice = 1;
        for (Object valor : valores) {
            if (valor instanceof byte[] bytes) {
                comando.setBytes(indice++, bytes);
            } else {
                // O PostgreSQL interpreta o valor textual conforme o tipo da coluna.
                comando.setObject(indice++, valor, Types.OTHER);
            }
        }
        return indice;
    }
}
