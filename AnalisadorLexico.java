import java.io.*;
import java.util.*;

/**
 * Responsável pela Análise Léxica (Scanner).
 * Lê o código-fonte caractere por caractere e agrupa-os em Tokens.
 * Funciona baseada em um Autômato Finito Determinístico (DFA).
 */
public class AnalisadorLexico {

  // Mapa estático para busca rápida de palavras reservadas (ex: IF, WHILE)
  // Isso evita ter que criar um estado no autômato para cada palavra específica.
  private static final Map<String, Token.TokenTipo> PALAVRAS_RESERVADAS;
  static {
    PALAVRAS_RESERVADAS = new HashMap<>();
    PALAVRAS_RESERVADAS.put("ABSOLUTE", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("ARRAY", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("BEGIN", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("CASE", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("CHAR", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("CONST", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("DIV", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("DO", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("DOWNTO", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("ELSE", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("END", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("EXTERNAL", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("FILE", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("FOR", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("FORWARD", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("FUNC", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("FUNCTION", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("GOTO", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("IF", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("IMPLEMENTATION", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("INTEGER", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("INTERFACE", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("INTERRUPT", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("LABEL", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("MAIN", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("NIL", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("NIT", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("OF", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("PROC", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("PROGRAM", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("REAL", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("RECORD", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("REPEAT", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("SET", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("SHL", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("SHR", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("STRING", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("THEN", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("TO", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("TYPE", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("UNIT", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("UNTIL", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("USES", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("VAR", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("WHILE", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("WITH", Token.TokenTipo.PALAVRA_RESERVADA);
    PALAVRAS_RESERVADAS.put("XOR", Token.TokenTipo.PALAVRA_RESERVADA);

    // Mapeamento de operadores que também são palavras reservadas
    PALAVRAS_RESERVADAS.put("MOD", Token.TokenTipo.OPERADOR_ARITMETICO);
    PALAVRAS_RESERVADAS.put("AND", Token.TokenTipo.OPERADOR_LOGICO);
    PALAVRAS_RESERVADAS.put("OR", Token.TokenTipo.OPERADOR_LOGICO);
    PALAVRAS_RESERVADAS.put("NOT", Token.TokenTipo.OPERADOR_LOGICO);
  }

  private final TabelaSimbolos tabelaSimbolos;
  private final List<Token> tokensEncontrados;
  private final String conteudoArquivo;
  private int indice; // Cursor de leitura atual no arquivo

  // --- Definição dos Estados do Autômato Finito ---
  private static final int ESTADO_INICIAL = 0;
  private static final int ESTADO_ID_PR = 1; // Identificador ou Palavra Reservada
  private static final int ESTADO_NUM_INT = 2; // Número Inteiro
  private static final int ESTADO_NUM_REAL_PONTO = 3; // Leu número e ponto (ex: "10.")
  private static final int ESTADO_NUM_REAL = 4; // Número Real completo
  private static final int ESTADO_NUM_REAL_E = 5; // Notação científica (ex: "10e")
  private static final int ESTADO_NUM_REAL_SIMBOLO = 6; // Sinal da notação (ex: "10e-")
  private static final int ESTADO_NUM_REAL_FINAL = 7; // Real finalizado após notação
  private static final int ESTADO_OP_ARITMETICO = 8;
  private static final int ESTADO_OP_RELACIONAL_MENOR = 9; // Leu "<"
  private static final int ESTADO_OP_RELACIONAL_MENOR_FINAL = 10; // Leu "<=" ou "<>"
  private static final int ESTADO_OP_RELACIONAL_MAIOR = 11; // Leu ">"
  private static final int ESTADO_OP_RELACIONAL_MAIOR_FINAL = 12; // Leu ">="
  private static final int ESTADO_OP_RELACIONAL_IGUAL = 13; // Leu "="
  private static final int ESTADO_SIMBOLO_ESPECIAL = 14;
  private static final int ESTADO_SIMBOLO_ESPECIAL_OR_ATRIBUICAO = 15; // Leu ":"
  private static final int ESTADO_ATRIBUICAO = 16; // Leu ":="
  private static final int ESTADO_FIM = 17; // Ponto final "."
  private static final int ESTADO_COMENTARIO_BLOCO_1 = 18; // Início comentário "/*"
  private static final int ESTADO_COMENTARIO_BLOCO_2 = 19; // Fim comentário "*/"
  private static final int ESTADO_CHAR = 20; // Início de char (aspas simples)
  private static final int ESTADO_CHAR_FINAL = 21;
  private static final int ESTADO_STRING = 22; // Início de string (aspas duplas)
  private static final int ESTADO_STRING_FINAL = 23;
  private static final int ESTADO_ERRO = 99;

  public AnalisadorLexico(String caminhoArquivo) throws IOException {
    this.tabelaSimbolos = new TabelaSimbolos();
    this.tokensEncontrados = new ArrayList<>();
    this.indice = 0;
    this.conteudoArquivo = lerArquivo(caminhoArquivo);
  }

  // Lê todo o conteúdo do arquivo para uma String na memória
  private String lerArquivo(String caminho) throws IOException {
    StringBuilder content = new StringBuilder();
    try (BufferedReader br = new BufferedReader(new FileReader(caminho))) {
      String line;
      while ((line = br.readLine()) != null) {
        content.append(line).append(" "); // Adiciona espaço para evitar colar linhas
      }
    }
    return content.toString();
  }

  /**
   * Método principal do Scanner.
   * Executa o loop do autômato até o fim do arquivo.
   */
  public void analisar() {
    int estadoAtual = ESTADO_INICIAL;
    StringBuilder lexema = new StringBuilder(); // Acumula os caracteres do token atual

    while (indice < conteudoArquivo.length()) {
      char caractereAtual = conteudoArquivo.charAt(indice);

      // Tratamento de espaços em branco (ignora, exceto se estiver dentro de
      // String/Char/Comentário)
      if (Character.isWhitespace(caractereAtual) &&
          estadoAtual != ESTADO_COMENTARIO_BLOCO_1 &&
          estadoAtual != ESTADO_COMENTARIO_BLOCO_2 &&
          estadoAtual != ESTADO_CHAR &&
          estadoAtual != ESTADO_STRING &&
          estadoAtual != ESTADO_SIMBOLO_ESPECIAL_OR_ATRIBUICAO && // Cuidado com ": " vs ":="
          estadoAtual != ESTADO_OP_RELACIONAL_MENOR &&
          estadoAtual != ESTADO_OP_RELACIONAL_MAIOR) {

        // Se encontrou espaço e já tinha algo lido, finaliza o token atual
        if (lexema.length() > 0) {
          processarLexemaCompleto(lexema.toString(), estadoAtual);
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
        }
        indice++;
        continue;
      }

      // --- Início do Switch do Autômato ---
      switch (estadoAtual) {
        case ESTADO_INICIAL:
          // Decide para qual estado ir baseado no primeiro caractere
          if (Character.isLetter(caractereAtual)) {
            estadoAtual = ESTADO_ID_PR;
            lexema.append(caractereAtual);
            indice++;
          } else if (Character.isDigit(caractereAtual)) {
            estadoAtual = ESTADO_NUM_INT;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '/' && pegarProximoCaractere() == '*') {
            estadoAtual = ESTADO_COMENTARIO_BLOCO_1;
            indice++;
          } else if (caractereAtual == '+' || caractereAtual == '-' || caractereAtual == '*' || caractereAtual == '/') {
            estadoAtual = ESTADO_OP_ARITMETICO;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '<') {
            estadoAtual = ESTADO_OP_RELACIONAL_MENOR;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '>') {
            estadoAtual = ESTADO_OP_RELACIONAL_MAIOR;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '=') {
            estadoAtual = ESTADO_OP_RELACIONAL_IGUAL;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '(' || caractereAtual == ')' || caractereAtual == ',' || caractereAtual == ';') {
            estadoAtual = ESTADO_SIMBOLO_ESPECIAL;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == ':') {
            estadoAtual = ESTADO_SIMBOLO_ESPECIAL_OR_ATRIBUICAO;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '.') {
            estadoAtual = ESTADO_FIM;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '\'') {
            estadoAtual = ESTADO_CHAR;
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '"') {
            estadoAtual = ESTADO_STRING;
            lexema.append(caractereAtual);
            indice++;
          } else {
            indice++; // Caractere inválido/ignorado no estado inicial
          }
          break;

        case ESTADO_ID_PR:
          // Continua lendo letras/números/underline. Se vier outro, fecha o token.
          if (Character.isLetterOrDigit(caractereAtual) || caractereAtual == '_') {
            lexema.append(caractereAtual);
            indice++;
          } else {
            processarLexemaCompleto(lexema.toString(), ESTADO_ID_PR);
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
            // Nota: Não incrementa índice aqui para reprocessar o caractere no estado
            // INICIAL
          }
          break;

        case ESTADO_NUM_INT:
          if (Character.isDigit(caractereAtual)) {
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == '.') {
            // Transição para Real
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_NUM_REAL_PONTO;
            indice++;
          } else {
            processarLexemaCompleto(lexema.toString(), ESTADO_NUM_INT);
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
          }
          break;

        // ... [Lógica similar para os demais estados numéricos] ...

        case ESTADO_NUM_REAL_PONTO:
          if (Character.isDigit(caractereAtual)) {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_NUM_REAL;
            indice++;
          } else {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_ERRO; // Ex: "12.a"
            indice++;
          }
          break;

        case ESTADO_NUM_REAL:
          if (Character.isDigit(caractereAtual)) {
            lexema.append(caractereAtual);
            indice++;
          } else if (caractereAtual == 'e' || caractereAtual == 'E') {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_NUM_REAL_E;
            indice++;
          } else {
            processarLexemaCompleto(lexema.toString(), ESTADO_NUM_REAL);
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
          }
          break;

        case ESTADO_NUM_REAL_E:
          if (caractereAtual == '-' || caractereAtual == '+') {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_NUM_REAL_SIMBOLO;
            indice++;
          } else {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_ERRO;
            indice++;
          }
          break;

        case ESTADO_NUM_REAL_SIMBOLO:
          if (Character.isDigit(caractereAtual)) {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_NUM_REAL_FINAL;
            indice++;
          } else {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_ERRO;
            indice++;
          }
          break;

        case ESTADO_NUM_REAL_FINAL:
          if (Character.isDigit(caractereAtual)) {
            lexema.append(caractereAtual);
            indice++;
          } else {
            processarLexemaCompleto(lexema.toString(), ESTADO_NUM_REAL_FINAL);
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
          }
          break;

        case ESTADO_OP_ARITMETICO:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.OPERADOR_ARITMETICO));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_OP_RELACIONAL_MENOR:
          if (caractereAtual == '=' || caractereAtual == '>') { // <= ou <>
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_OP_RELACIONAL_MENOR_FINAL;
            indice++;
          } else {
            tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.OPERADOR_RELACIONAL));
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
          }
          break;

        // ... [Outros casos relacionais e de atribuição seguem a mesma lógica] ...

        case ESTADO_OP_RELACIONAL_MENOR_FINAL:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.OPERADOR_RELACIONAL));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_OP_RELACIONAL_MAIOR:
          if (caractereAtual == '=') {
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_OP_RELACIONAL_MAIOR_FINAL;
            indice++;
          } else {
            tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.OPERADOR_RELACIONAL));
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
          }
          break;

        case ESTADO_OP_RELACIONAL_MAIOR_FINAL:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.OPERADOR_RELACIONAL));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_OP_RELACIONAL_IGUAL:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.OPERADOR_RELACIONAL));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_SIMBOLO_ESPECIAL:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.SIMBOLO_ESPECIAL));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_SIMBOLO_ESPECIAL_OR_ATRIBUICAO:
          if (caractereAtual == '=') { // Virou :=
            lexema.append(caractereAtual);
            estadoAtual = ESTADO_ATRIBUICAO;
            indice++;
          } else { // Ficou apenas :
            tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.SIMBOLO_ESPECIAL));
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
          }
          break;

        case ESTADO_ATRIBUICAO:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.ATRIBUICAO));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_FIM:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.FIM));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_COMENTARIO_BLOCO_1:
          if (caractereAtual == '*') {
            estadoAtual = ESTADO_COMENTARIO_BLOCO_2;
          }
          indice++;
          break;

        case ESTADO_COMENTARIO_BLOCO_2:
          if (caractereAtual == '/') {
            estadoAtual = ESTADO_INICIAL; // Fechou o comentário */
          } else if (caractereAtual != '*') {
            estadoAtual = ESTADO_COMENTARIO_BLOCO_1; // Falso alarme, volta a consumir
          }
          indice++;
          break;

        case ESTADO_CHAR:
          lexema.append(caractereAtual);
          if (caractereAtual == '\\') { // Tratamento de escape char
            lexema.append(pegarProximoCaractere());
            indice++;
          }
          estadoAtual = ESTADO_CHAR_FINAL;
          indice++;
          break;

        // ... [Estados finais de String e Char] ...

        case ESTADO_CHAR_FINAL:
          lexema.append(caractereAtual);
          if (caractereAtual == '\'') {
            tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.CHAR));
            lexema.setLength(0);
            estadoAtual = ESTADO_INICIAL;
            indice++;
          } else {
            estadoAtual = ESTADO_ERRO;
            indice++;
          }
          break;

        case ESTADO_STRING:
          lexema.append(caractereAtual);
          if (caractereAtual == '\\' && pegarProximoCaractere() == '"') {
            lexema.append(pegarProximoCaractere());
            estadoAtual = ESTADO_STRING;
            indice++;
          } else if (caractereAtual == '"') {
            estadoAtual = ESTADO_STRING_FINAL;
          }
          indice++;
          break;

        case ESTADO_STRING_FINAL:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.STRING));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          break;

        case ESTADO_ERRO:
          lexema.append(caractereAtual);
          processarLexemaCompleto(lexema.toString(), ESTADO_ERRO);
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          indice++;
          break;

        default:
          tokensEncontrados.add(new Token(lexema.toString(), Token.TokenTipo.ERRO));
          lexema.setLength(0);
          estadoAtual = ESTADO_INICIAL;
          indice++;
          break;
      }
    }

    // Se o arquivo acabou e sobrou algo no buffer
    if (lexema.length() > 0) {
      processarLexemaCompleto(lexema.toString(), estadoAtual);
    }
  }

  /**
   * Finaliza o reconhecimento de um token, classificando-o.
   * Diferencia, por exemplo, Identificadores de Palavras Reservadas.
   */
  private void processarLexemaCompleto(String lexema, int estadoFinal) {
    String lexemaMaiusculo = lexema.toUpperCase();

    if (estadoFinal == ESTADO_ID_PR) {
      if (PALAVRAS_RESERVADAS.containsKey(lexemaMaiusculo)) {
        tokensEncontrados.add(new Token(lexema, PALAVRAS_RESERVADAS.get(lexemaMaiusculo)));
      } else {
        tabelaSimbolos.inserir(lexema); // Cadastra novos identificadores
        tokensEncontrados.add(new Token(lexema, Token.TokenTipo.IDENTIFICADOR));
      }
    } else if (estadoFinal == ESTADO_NUM_INT) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.NUMERO_INTEIRO));
    } else if (estadoFinal == ESTADO_NUM_REAL || estadoFinal == ESTADO_NUM_REAL_FINAL) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.NUMERO_REAL));
    } else if (estadoFinal == ESTADO_ERRO) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.ERRO));
    } else if (estadoFinal == ESTADO_CHAR_FINAL) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.CHAR));
    } else if (estadoFinal == ESTADO_STRING_FINAL) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.STRING));
    }
    // ... [Outros mapeamentos diretos de estado para tipo] ...
    else if (estadoFinal == ESTADO_OP_ARITMETICO) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.OPERADOR_ARITMETICO));
    } else if (estadoFinal == ESTADO_OP_RELACIONAL_IGUAL || estadoFinal == ESTADO_OP_RELACIONAL_MAIOR_FINAL
        || estadoFinal == ESTADO_OP_RELACIONAL_MENOR_FINAL) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.OPERADOR_RELACIONAL));
    } else if (estadoFinal == ESTADO_ATRIBUICAO) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.ATRIBUICAO));
    } else if (estadoFinal == ESTADO_SIMBOLO_ESPECIAL) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.SIMBOLO_ESPECIAL));
    } else if (estadoFinal == ESTADO_FIM) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.FIM));
    } else if (estadoFinal == ESTADO_SIMBOLO_ESPECIAL_OR_ATRIBUICAO) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.SIMBOLO_ESPECIAL));
    } else if (estadoFinal == ESTADO_OP_RELACIONAL_MAIOR || estadoFinal == ESTADO_OP_RELACIONAL_MENOR) {
      tokensEncontrados.add(new Token(lexema, Token.TokenTipo.OPERADOR_RELACIONAL));
    }
  }

  public List<Token> getTokensEncontrados() {
    return tokensEncontrados;
  }

  public TabelaSimbolos getTabelaSimbolos() {
    return tabelaSimbolos;
  }

  private char pegarProximoCaractere() {
    return (indice + 1 < conteudoArquivo.length()) ? conteudoArquivo.charAt(indice + 1) : '\0';
  }

  public void criarArquivoSaida(String nomeArquivoSaida) throws IOException {
    try (BufferedWriter writer = new BufferedWriter(new FileWriter(nomeArquivoSaida))) {
      for (Token token : tokensEncontrados) {
        writer.write(token.getLexema() + " - " + token.getTipo());
        writer.newLine();
      }
    }
  }
}