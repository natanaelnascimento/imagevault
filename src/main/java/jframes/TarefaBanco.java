package jframes;

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Window;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

final class TarefaBanco {
    private TarefaBanco() {
    }

    static <T> T executar(Window janela, String mensagem, Callable<T> tarefa) throws Exception {
        JDialog progresso = new JDialog(janela, "ImageVault", Dialog.ModalityType.APPLICATION_MODAL);
        progresso.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        JPanel painel = new JPanel(new BorderLayout(0, 10));
        painel.setBorder(new EmptyBorder(16, 20, 16, 20));
        painel.add(new JLabel(mensagem), BorderLayout.NORTH);
        JProgressBar indicador = new JProgressBar();
        indicador.setIndeterminate(true);
        painel.add(indicador, BorderLayout.CENTER);
        progresso.setContentPane(painel);
        progresso.pack();
        progresso.setLocationRelativeTo(janela);

        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() throws Exception {
                return tarefa.call();
            }

            @Override
            protected void done() {
                progresso.dispose();
            }
        };
        worker.execute();
        progresso.setVisible(true);
        try {
            return worker.get();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw ex;
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof Exception causa) throw causa;
            throw ex;
        }
    }
}
