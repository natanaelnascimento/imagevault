/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package jframes;

import java.io.File;
import javax.imageio.ImageIO;

/**
 *
 * @author Natan Nascimento
 */
public class Filtro extends javax.swing.filechooser.FileFilter {

    private boolean valido(String filename) {
        if(filename != null) {
            String[] formatos = ImageIO.getReaderFileSuffixes();
            for (String temp : formatos) {
                if (filename.endsWith("." + temp)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean accept(File file) {
        String filename = file.getName();
        return (valido(filename)) || (file.isDirectory());
    }

    public String getDescription() {
        return "Arquivos de imagem";
    }
}
