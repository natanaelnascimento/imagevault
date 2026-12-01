package imagevault;

import java.awt.EventQueue;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import jframes.Menu;
import jframes.SessaoBanco;

/**
 * @author nnascimen7o
 */
public final class ImageVault {
    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException ignored) {
                // Usa a aparência padrão do Swing quando Nimbus estiver indisponível.
            }
            Menu menu = new Menu(new SessaoBanco());
            menu.setLocationRelativeTo(null);
            menu.setVisible(true);
        });
    }
}
