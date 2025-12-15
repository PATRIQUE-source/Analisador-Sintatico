import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.util.*;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class InterfaceController implements Initializable {
  @FXML
  private TextArea fonte;
  @FXML
  private Label status;
  @FXML
  private Button selecionar;
  @FXML
  private Button salvarArquivo; // Novo botão
  @FXML
  private Button analisar;
  @FXML
  private Button salvar;

  @FXML
  private TableView<Token> tabelaDeTokens;
  @FXML
  private TableColumn<Token, String> lexema;
  @FXML
  private TableColumn<Token, String> tipo;
  @FXML
  private ListView<String> listaDeSimbolos;

  @FXML
  private TableView<Map<String, String>> tabelaSLR;

  @FXML
  private TableView<AnalisadorSintatico.LogPasso> tabelaSimulacao;
  @FXML
  private TableColumn<AnalisadorSintatico.LogPasso, String> colPasso;
  @FXML
  private TableColumn<AnalisadorSintatico.LogPasso, String> colPilha;
  @FXML
  private TableColumn<AnalisadorSintatico.LogPasso, String> colEntrada;
  @FXML
  private TableColumn<AnalisadorSintatico.LogPasso, String> colAcao;

  private File arquivoSelecionado;
  private AnalisadorLexico analisadorLexico;
  private AnalisadorSintatico analisadorSintatico;

  @Override
  public void initialize(URL location, ResourceBundle resources) {
    lexema.setCellValueFactory(new PropertyValueFactory<>("lexema"));
    tipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));

    colPasso.setCellValueFactory(new PropertyValueFactory<>("passo"));
    colPilha.setCellValueFactory(new PropertyValueFactory<>("pilha"));
    colEntrada.setCellValueFactory(new PropertyValueFactory<>("entrada"));
    colAcao.setCellValueFactory(new PropertyValueFactory<>("acao"));

    analisar.setDisable(true);
    salvar.setDisable(true);
    // salvarArquivo fica habilitado sempre para permitir salvar novos rascunhos
  }

  @FXML
  void handleSelecionarArquivo(ActionEvent event) {
    FileChooser fileChooser = new FileChooser();
    fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Texto (*.txt)", "*.txt"));
    Stage stage = (Stage) selecionar.getScene().getWindow();
    File arquivo = fileChooser.showOpenDialog(stage);

    if (arquivo != null) {
      this.arquivoSelecionado = arquivo;
      status.setText("Selecionado: " + arquivo.getName());
      analisar.setDisable(false);
      try {
        String conteudo = new String(Files.readAllBytes(arquivo.toPath()));
        fonte.setText(conteudo);
      } catch (IOException e) {
        e.printStackTrace();
        status.setText("Erro ao ler arquivo.");
      }
    }
  }

  // Novo método para salvar as alterações do código no arquivo
  @FXML
  void handleSalvarArquivo(ActionEvent event) {
    String conteudo = fonte.getText();

    if (this.arquivoSelecionado == null) {
      // Se não tem arquivo aberto, abre diálogo para salvar como novo
      FileChooser fileChooser = new FileChooser();
      fileChooser.setTitle("Salvar Código Fonte");
      fileChooser.setInitialFileName("programa.txt");
      fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Texto (*.txt)", "*.txt"));

      Stage stage = (Stage) selecionar.getScene().getWindow();
      File novoArquivo = fileChooser.showSaveDialog(stage);

      if (novoArquivo != null) {
        this.arquivoSelecionado = novoArquivo;
        salvarConteudoNoArquivo(novoArquivo, conteudo);
        analisar.setDisable(false); // Habilita análise agora que temos um arquivo
      }
    } else {
      // Se já tem arquivo, salva direto nele
      salvarConteudoNoArquivo(this.arquivoSelecionado, conteudo);
    }
  }

  private void salvarConteudoNoArquivo(File arquivo, String conteudo) {
    try (BufferedWriter writer = new BufferedWriter(new FileWriter(arquivo))) {
      writer.write(conteudo);
      status.setText("Código salvo em: " + arquivo.getName());
    } catch (IOException e) {
      e.printStackTrace();
      status.setText("Erro ao salvar código: " + e.getMessage());
    }
  }

  @FXML
  void handleAnalisar(ActionEvent event) {
    // Se o usuário digitou algo novo mas não salvou, a análise pode ser feita
    // Mas para o Lexico ler, precisamos garantir que o que ele lê é o que está na
    // tela.
    // O AnalisadorLexico original lê do arquivo físico.

    // Opcional: Auto-salvar antes de analisar para garantir consistência
    if (this.arquivoSelecionado != null) {
      handleSalvarArquivo(null);
    } else {
      status.setText("Salve o arquivo antes de analisar.");
      return;
    }

    try {
      // Recarrega o lexico com o arquivo (agora atualizado)
      this.analisadorLexico = new AnalisadorLexico(this.arquivoSelecionado.getAbsolutePath());
      this.analisadorSintatico = new AnalisadorSintatico(this.analisadorLexico);
      this.analisadorSintatico.analisar();

      tabelaDeTokens.setItems(FXCollections.observableArrayList(this.analisadorLexico.getTokensEncontrados()));
      listaDeSimbolos
          .setItems(FXCollections.observableArrayList(this.analisadorLexico.getTabelaSimbolos().getTabela().keySet()));

      construirTabelaSLRVisual();

      tabelaSimulacao.setItems(FXCollections.observableArrayList(this.analisadorSintatico.getLogExecucao()));
      status.setText("Análise Concluída. " + this.analisadorSintatico.getNumeroEstados() + " estados.");
      salvar.setDisable(false);

    } catch (IOException e) {
      status.setText("Erro: " + e.getMessage());
      e.printStackTrace();
    }
  }

  private void construirTabelaSLRVisual() {
    tabelaSLR.getColumns().clear();
    tabelaSLR.getItems().clear();

    TableColumn<Map<String, String>, String> colEstado = new TableColumn<>("Estado");
    colEstado.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().get("ESTADO")));
    colEstado.setPrefWidth(60);
    colEstado.setStyle("-fx-font-weight: bold; -fx-alignment: CENTER;");
    tabelaSLR.getColumns().add(colEstado);

    List<String> terminais = new ArrayList<>(analisadorSintatico.getTerminais());
    Collections.sort(terminais);

    TableColumn<Map<String, String>, String> headerAction = new TableColumn<>("ACTION");
    for (String term : terminais) {
      TableColumn<Map<String, String>, String> col = new TableColumn<>(term);
      col.setCellValueFactory(data -> {
        String val = data.getValue().get(term);
        return new SimpleStringProperty(val == null ? "" : val);
      });
      col.setPrefWidth(50);
      col.setStyle("-fx-alignment: CENTER;");
      headerAction.getColumns().add(col);
    }
    tabelaSLR.getColumns().add(headerAction);

    List<String> naoTerminais = new ArrayList<>(analisadorSintatico.getNaoTerminais());
    naoTerminais.remove("S'");
    Collections.sort(naoTerminais);

    TableColumn<Map<String, String>, String> headerGoto = new TableColumn<>("GOTO");
    for (String nt : naoTerminais) {
      TableColumn<Map<String, String>, String> col = new TableColumn<>(nt);
      col.setCellValueFactory(data -> {
        String val = data.getValue().get(nt);
        return new SimpleStringProperty(val == null ? "" : val);
      });
      col.setPrefWidth(60);
      col.setStyle("-fx-alignment: CENTER;");
      headerGoto.getColumns().add(col);
    }
    tabelaSLR.getColumns().add(headerGoto);

    ObservableList<Map<String, String>> linhas = FXCollections.observableArrayList();
    int numEstados = analisadorSintatico.getNumeroEstados();
    Map<Integer, Map<String, String>> action = analisadorSintatico.getActionTable();
    Map<Integer, Map<String, Integer>> gotoTable = analisadorSintatico.getGotoTable();

    for (int i = 0; i < numEstados; i++) {
      Map<String, String> linha = new HashMap<>();
      linha.put("ESTADO", String.valueOf(i));

      if (action.containsKey(i)) {
        for (Map.Entry<String, String> entry : action.get(i).entrySet()) {
          linha.put(entry.getKey(), entry.getValue());
        }
      }
      if (gotoTable.containsKey(i)) {
        for (Map.Entry<String, Integer> entry : gotoTable.get(i).entrySet()) {
          linha.put(entry.getKey(), String.valueOf(entry.getValue()));
        }
      }
      linhas.add(linha);
    }
    tabelaSLR.setItems(linhas);
  }

  @FXML
  void handleSalvarResultado(ActionEvent event) {
    if (this.analisadorLexico == null) {
      status.setText("Erro: Realize a análise antes de salvar.");
      return;
    }

    FileChooser fileChooser = new FileChooser();
    fileChooser.setTitle("Salvar Resultado");
    fileChooser.setInitialFileName("saida.txt");
    fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Texto (*.txt)", "*.txt"));

    Stage stage = (Stage) salvar.getScene().getWindow();
    File arquivoSaida = fileChooser.showSaveDialog(stage);

    if (arquivoSaida != null) {
      try {
        this.analisadorLexico.criarArquivoSaida(arquivoSaida.getAbsolutePath());
        status.setText("Salvo: " + arquivoSaida.getName());
      } catch (IOException e) {
        e.printStackTrace();
      }
    }
  }
}