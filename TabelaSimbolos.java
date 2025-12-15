import java.util.HashMap;
import java.util.Map;

/**
 * Gerencia a Tabela de Símbolos do compilador.
 * Armazena informações sobre identificadores, como seus lexemas.
 * * Para simplificar, esta tabela associa o lexema ao tipo léxico
 * IDENTIFICADOR.
 * * @author Luan e Patrique
 * 
 * @version 1.0
 */
public class TabelaSimbolos {

  // Mapa principal que armazena os identificadores.
  // Chave: O lexema (nome da variável/função).
  // Valor: O tipo de token (neste caso, fixo como IDENTIFICADOR).
  private final Map<String, Token.TokenTipo> tabela;

  /**
   * Construtor padrão que inicializa a Tabela de Símbolos com um novo HashMap.
   */
  public TabelaSimbolos() {
    this.tabela = new HashMap<>();
  }

  /**
   * Insere um novo lexema na tabela de símbolos, se ele ainda não estiver
   * presente.
   * * Identificadores são armazenados com o tipo fixo TokenTipo.IDENTIFICADOR.
   * * @param lexema A string do identificador a ser inserido.
   */
  public void inserir(String lexema) {
    // Verifica se o identificador já existe para evitar duplicação.
    if (!tabela.containsKey(lexema)) {
      // Associa o lexema ao seu tipo léxico (IDENTIFICADOR)
      tabela.put(lexema, Token.TokenTipo.IDENTIFICADOR);
    }
  }

  /**
   * Verifica se um determinado lexema está registrado na Tabela de Símbolos,
   * confirmando que ele é um identificador válido.
   * * @param lexema A string a ser verificada.
   * 
   * @return true se o lexema for um identificador registrado; false caso
   *         contrário.
   */
  public boolean ehIdentificador(String lexema) {
    return tabela.containsKey(lexema);
  }

  /**
   * Retorna o mapa completo da Tabela de Símbolos.
   * * Este método é útil para depuração e para a fase de Análise Semântica.
   * * @return O Mapa (Lexema -> TokenTipo) contendo todos os símbolos.
   */
  public Map<String, Token.TokenTipo> getTabela() {
    return tabela;
  }
}