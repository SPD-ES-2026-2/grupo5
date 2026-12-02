package br.ufg.inf.canteiro.desktop.util;

import br.ufg.inf.canteiro.comum.erro.EntidadeNaoEncontradaException;
import br.ufg.inf.canteiro.comum.erro.RegraDeNegocioException;
import br.ufg.inf.canteiro.comum.erro.ValidacaoException;
import br.ufg.inf.canteiro.orm.PersistenciaException;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextArea;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Alertas padronizados da aplicação (confirmação, aviso, erro) e a tradução de exceções em retorno visual.
 *
 * <ul>
 *   <li>{@link ValidacaoException}: destaca os campos do formulário; os campos sem controle vão num aviso;</li>
 *   <li>{@link RegraDeNegocioException} e {@link EntidadeNaoEncontradaException}: alerta de aviso;</li>
 *   <li>{@link PersistenciaException} e demais: alerta de erro com detalhes, registrado no log.</li>
 * </ul>
 */
public final class Alertas {

    private static final Logger LOG = LoggerFactory.getLogger(Alertas.class);
    private static final String CSS = Alertas.class.getResource("/br/ufg/inf/canteiro/desktop/view/css/canteiro.css")
            .toExternalForm();

    private Alertas() {
    }

    /**
     * Pede confirmação antes de uma ação destrutiva.
     *
     * @param dono     janela dona do alerta (pode ser nula)
     * @param titulo   título curto (ex.: "Excluir obra")
     * @param mensagem pergunta ao usuário
     * @param acao     texto do botão de confirmação (ex.: "Excluir")
     * @return {@code true} se o usuário confirmou
     */
    public static boolean confirmar(Window dono, String titulo, String mensagem, String acao) {
        ButtonType confirmar = new ButtonType(acao, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelar = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alerta = criar(Alert.AlertType.CONFIRMATION, dono, titulo, mensagem);
        alerta.getButtonTypes().setAll(confirmar, cancelar);
        alerta.getDialogPane().lookupButton(confirmar).getStyleClass().add("botao-perigo");
        return alerta.showAndWait().filter(confirmar::equals).isPresent();
    }

    /**
     * Mostra um aviso (regra de negócio violada, registro não encontrado).
     *
     * @param dono     janela dona do alerta (pode ser nula)
     * @param titulo   título curto
     * @param mensagem mensagem ao usuário
     */
    public static void aviso(Window dono, String titulo, String mensagem) {
        criar(Alert.AlertType.WARNING, dono, titulo, mensagem).showAndWait();
    }

    /**
     * Mostra uma informação.
     *
     * @param dono     janela dona do alerta (pode ser nula)
     * @param titulo   título curto
     * @param mensagem mensagem ao usuário
     */
    public static void informacao(Window dono, String titulo, String mensagem) {
        criar(Alert.AlertType.INFORMATION, dono, titulo, mensagem).showAndWait();
    }

    /**
     * Mostra um erro inesperado, com o rastreamento da exceção em uma área expansível.
     *
     * @param dono     janela dona do alerta (pode ser nula)
     * @param titulo   título curto
     * @param mensagem mensagem ao usuário
     * @param erro     exceção ocorrida (pode ser nula)
     */
    public static void erro(Window dono, String titulo, String mensagem, Throwable erro) {
        Alert alerta = criar(Alert.AlertType.ERROR, dono, titulo, mensagem);
        if (erro != null) {
            StringWriter rastro = new StringWriter();
            erro.printStackTrace(new PrintWriter(rastro));
            TextArea detalhes = new TextArea(rastro.toString());
            detalhes.setEditable(false);
            detalhes.setWrapText(false);
            detalhes.setPrefRowCount(12);
            alerta.getDialogPane().setExpandableContent(detalhes);
        }
        alerta.showAndWait();
    }

    /**
     * Trata uma exceção vinda de um service conforme o seu tipo (ver a documentação da classe).
     *
     * @param dono       janela dona do alerta (pode ser nula)
     * @param erro       exceção ocorrida
     * @param formulario formulário cujos campos devem ser destacados (pode ser nulo)
     */
    public static void tratar(Window dono, Throwable erro, ValidacaoFormulario formulario) {
        Throwable causa = desembrulhar(erro);
        if (causa instanceof ValidacaoException validacao) {
            Map<String, String> restantes = formulario == null ? validacao.getErros() : formulario.aplicar(validacao);
            if (!restantes.isEmpty()) {
                aviso(dono, "Dados inválidos", restantes.entrySet().stream()
                        .map(e -> "• " + e.getKey() + ": " + e.getValue())
                        .collect(Collectors.joining("\n")));
            }
        } else if (causa instanceof RegraDeNegocioException) {
            aviso(dono, "Operação não permitida", causa.getMessage());
        } else if (causa instanceof EntidadeNaoEncontradaException) {
            aviso(dono, "Registro não encontrado", causa.getMessage()
                    + "\nEle pode ter sido excluído. Atualize a tela.");
        } else if (causa instanceof PersistenciaException) {
            LOG.error("Falha no banco de dados", causa);
            erro(dono, "Falha no banco de dados", "Não foi possível acessar o banco local.", causa);
        } else {
            LOG.error("Erro inesperado", causa);
            erro(dono, "Erro inesperado", causa.getMessage() == null ? causa.getClass().getSimpleName()
                    : causa.getMessage(), causa);
        }
    }

    private static Throwable desembrulhar(Throwable erro) {
        Throwable atual = erro;
        while ((atual instanceof java.util.concurrent.CompletionException
                || atual instanceof java.util.concurrent.ExecutionException
                || atual instanceof java.lang.reflect.InvocationTargetException)
                && atual.getCause() != null) {
            atual = atual.getCause();
        }
        return atual;
    }

    private static Alert criar(Alert.AlertType tipo, Window dono, String titulo, String mensagem) {
        Alert alerta = new Alert(tipo);
        if (dono != null) {
            alerta.initOwner(dono);
        }
        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        alerta.setContentText(mensagem);
        alerta.getDialogPane().getStylesheets().add(CSS);
        alerta.getDialogPane().getStyleClass().add("alerta");
        alerta.getDialogPane().setMinWidth(420);
        if (tipo != Alert.AlertType.CONFIRMATION) {
            alerta.getButtonTypes().setAll(new ButtonType("OK", ButtonBar.ButtonData.OK_DONE));
        }
        return alerta;
    }
}
