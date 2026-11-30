package jframes;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFileChooser;
import javax.swing.JFrame;

final class ArquivoImagem {
    record Selecionado(File arquivo, BufferedImage imagem) {}

    private ArquivoImagem() {
    }

    static Selecionado escolher(JFrame janela, File anterior) throws IOException {
        JFileChooser seletor = new JFileChooser(anterior == null ? null : anterior.getParentFile());
        seletor.setFileFilter(new Filtro());
        if (seletor.showOpenDialog(janela) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File arquivo = seletor.getSelectedFile();
        BufferedImage imagem = ImageIO.read(arquivo);
        if (imagem == null) {
            throw new IOException("O arquivo selecionado não contém uma imagem reconhecida.");
        }
        return new Selecionado(arquivo, imagem);
    }

    static ImageIcon previa(BufferedImage imagem) {
        double escala = 250.0 / Math.max(imagem.getWidth(), imagem.getHeight());
        int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));
        return new ImageIcon(imagem.getScaledInstance(largura, altura, Image.SCALE_SMOOTH));
    }
}
