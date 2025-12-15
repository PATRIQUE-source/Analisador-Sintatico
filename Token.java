/**
 * Representa uma unidade léxica (token) encontrada pelo Analisador Léxico.
 * Um token é a combinação de um lexema (a string literal) e seu tipo.
 * Esta classe é imutável.
 * * @author Luan e Patrique
 * 
 * @version 1.0
 */
public class Token {

  /**
   * Enumeração que define os possíveis tipos de tokens da linguagem.
   */
  public enum TokenTipo {
    PALAVRA_RESERVADA, // Ex: IF, WHILE, VAR
    IDENTIFICADOR, // Ex: variavel, x, i
    NUMERO_INTEIRO, // Ex: 1, 13
    NUMERO_REAL, // Ex: 1.33, 24.40e-04
    OPERADOR_ARITMETICO, // Ex: +, -, *, /, mod
    OPERADOR_RELACIONAL, // Ex: =, <, >, <=, >=, <>
    OPERADOR_LOGICO, // Ex: and, or, not
    SIMBOLO_ESPECIAL, // Ex: (, ), ,, ;, :, [
    ATRIBUICAO, // Ex: :=
    FIM, // Ex: .
    CHAR, // Constante Caractere (Ex: 'a')
    STRING, // Constante String (Ex: "texto")
    ERRO // Token não reconhecido ou mal formado
  };

  // A string literal exata encontrada no código-fonte.
  private final String lexema;
  // O tipo de token, definido pelo enum TokenTipo.
  private final TokenTipo tipo;

  /**
   * Construtor para criar um novo Token.
   * * @param lexema A string de caracteres que forma o token.
   * 
   * @param tipo O tipo léxico do token (ex: IDENTIFICADOR, NUMERO_INTEIRO).
   */
  public Token(String lexema, TokenTipo tipo) {
    this.lexema = lexema;
    this.tipo = tipo;
  }

  /**
   * Retorna uma representação em String do Token.
   * * @return O lexema seguido pelo tipo (Ex: "x IDENTIFICADOR").
   */
  @Override
  public String toString() {
    return lexema + " " + tipo;
  }

  /**
   * Obtém o lexema (string literal) do token.
   * * @return O lexema do token.
   */
  public String getLexema() {
    return lexema;
  }

  /**
   * Obtém o tipo do token.
   * * @return O enum TokenTipo que representa a classificação léxica do token.
   */
  public TokenTipo getTipo() {
    return tipo;
  }

  // Nota: O enum TipoToken está vazio e foi mantido apenas pela estrutura do
  // código original.
  /**
   * Enum vazia (pode ser removida se não for utilizada).
   */
  public enum TipoToken {
  }
}