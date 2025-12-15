import java.util.*;

/**
 * Analisador Sintatico Ascendente (Bottom-Up) baseado no algoritmo SLR(1).
 * SLR = Simple LR. Este analisador utiliza tabelas de ação (ACTION) e desvio (GOTO)
 * geradas a partir da gramatica definida na constante GRAMATICA_TXT.
 */
public class AnalisadorSintatico {

  /**
   * Classe auxiliar utilizada para registrar o histórico de execução.
   * Serve para exibir o "passo-a-passo" na interface grafica (tabela de simulação).
   */
  public static class LogPasso {
    String passo;
    String pilha;
    String entrada;
    String acao;

    public LogPasso(int passo, String pilha, String entrada, String acao) {
      this.passo = String.valueOf(passo);
      this.pilha = pilha;
      this.entrada = entrada;
      this.acao = acao;
    }

    public String getPasso() {
      return passo;
    }

    public String getPilha() {
      return pilha;
    }

    public String getEntrada() {
      return entrada;
    }

    public String getAcao() {
      return acao;
    }
  }

  /**
   * Representa um Item LR(0).
   * Um item consiste em uma regra de produção e uma posição (o "ponto")
   * que indica o quanto daquela regra ja foi processado.
   * Exemplo: A -> X . Y Z (o ponto esta após X)
   */
  class Item {
    int productionIndex; // indice da produção na lista 'gramatica'
    int dotPosition;     // Posição do ponto na regra (0 = inicio)

    public Item(int productionIndex, int dotPosition) {
      this.productionIndex = productionIndex;
      this.dotPosition = dotPosition;
    }

    // Equals e HashCode são essenciais para que os Sets de itens funcionem corretamente
    @Override
    public boolean equals(Object o) {
      if (this == o)
        return true;
      if (o == null || getClass() != o.getClass())
        return false;
      Item item = (Item) o;
      return productionIndex == item.productionIndex && dotPosition == item.dotPosition;
    }

    @Override
    public int hashCode() {
      return Objects.hash(productionIndex, dotPosition);
    }

    @Override
    public String toString() {
      Production p = gramatica.get(productionIndex);
      StringBuilder sb = new StringBuilder();
      sb.append(p.lhs).append(" -> ");
      if (p.rhs.isEmpty()) {
        sb.append(".");
      } else {
        for (int i = 0; i < p.rhs.size(); i++) {
          if (i == dotPosition)
            sb.append(". ");
          sb.append(p.rhs.get(i)).append(" ");
        }
        if (dotPosition == p.rhs.size())
          sb.append(".");
      }
      return sb.toString();
    }
  }

  /**
   * Representa uma Regra de Produção da gramatica (LHS -> RHS).
   * LHS: Left Hand Side (Não-terminal).
   * RHS: Right Hand Side (Lista de terminais e não-terminais).
   */
  static class Production {
    String lhs;
    List<String> rhs;

    public Production(String lhs, List<String> rhs) {
      this.lhs = lhs;
      this.rhs = rhs;
    }

    @Override
    public String toString() {
      return lhs + " -> " + (rhs.isEmpty() ? "ε" : String.join(" ", rhs));
    }
  }

  // --- VARIaVEIS DE INSTÂNCIA ---
  
  // Estruturas para armazenar a gramatica e os conjuntos auxiliares
  private List<Production> gramatica = new ArrayList<>();
  private Set<String> terminais = new HashSet<>();
  private Set<String> naoTerminais = new HashSet<>();
  
  // Conjuntos FIRST e FOLLOW usados na construção da tabela SLR
  private Map<String, Set<String>> first = new HashMap<>();
  private Map<String, Set<String>> follow = new HashMap<>();
  
  // A Coleção Canônica de Itens LR(0) - Cada Set<Item> é um "Estado" do autômato
  private List<Set<Item>> estados = new ArrayList<>();

  // Tabelas de analise sintatica
  // ACTION: Mapeia (Estado, Terminal) -> Ação (Shift, Reduce, Accept, Error)
  private Map<Integer, Map<String, String>> actionTable = new HashMap<>();
  // GOTO: Mapeia (Estado, Não-Terminal) -> Próximo Estado
  private Map<Integer, Map<String, Integer>> gotoTable = new HashMap<>();

  private AnalisadorLexico lexico;
  private List<LogPasso> logExecucao = new ArrayList<>();

  // --- GRAMaTICA CORRIGIDA (Suporte a CHAR e STRING) ---
  // Definição textual da gramatica. O simbolo 'ε' representa vazio.
  // Ajustada para evitar conflitos de shift-reduce no IF/ELSE e incluir novos tipos.
  private static final String GRAMATICA_TXT = "S' -> S\n" +
      "S -> program id ; CONSTS DECLS COMPOUND .\n" +
      "CONSTS -> const CONST_LIST\n" +
      "CONSTS -> ε\n" +
      "CONST_LIST -> id = num ;\n" +
      "CONST_LIST -> CONST_LIST id = num ;\n" +
      "IDLIST -> id\n" +
      "IDLIST -> IDLIST , id\n" +
      "DECLS -> var DECL_LIST\n" +
      "DECLS -> ε\n" +
      "DECL_LIST -> IDLIST : TYPE ;\n" +
      "DECL_LIST -> DECL_LIST IDLIST : TYPE ;\n" +
      "TYPE -> integer\n" +
      "TYPE -> boolean\n" +
      "TYPE -> real\n" +
      "TYPE -> char\n" +
      "TYPE -> string\n" + 
      "COMPOUND -> begin STMTLIST end\n" +
      "STMTLIST -> STATEMENT\n" +
      "STMTLIST -> STMTLIST ; STATEMENT\n" +
      "STATEMENT -> MATCHED_STMT\n" +
      "STATEMENT -> UNMATCHED_STMT\n" +
      "MATCHED_STMT -> if EXPR then MATCHED_STMT else MATCHED_STMT\n" +
      "MATCHED_STMT -> ASSIGNMENT\n" +
      "MATCHED_STMT -> COMPOUND\n" +
      "MATCHED_STMT -> REPETITION\n" +
      "MATCHED_STMT -> READ_STMT\n" +
      "MATCHED_STMT -> WRITE_STMT\n" +
      "MATCHED_STMT -> FOR_STMT\n" +
      "MATCHED_STMT -> ε\n" +
      "UNMATCHED_STMT -> if EXPR then STATEMENT\n" +
      "UNMATCHED_STMT -> if EXPR then MATCHED_STMT else UNMATCHED_STMT\n" +
      "ASSIGNMENT -> id := EXPR\n" +
      "REPETITION -> while EXPR do STATEMENT\n" +
      "FOR_STMT -> for id := EXPR to EXPR do STATEMENT\n" +
      "READ_STMT -> read ( IDLIST )\n" +
      "READ_STMT -> readln ( IDLIST )\n" +
      "READ_STMT -> readln\n" +
      "WRITE_STMT -> write ( EXPR_LIST )\n" +
      "WRITE_STMT -> writeln ( EXPR_LIST )\n" +
      "WRITE_STMT -> writeln\n" +
      "EXPR_LIST -> EXPR_ITEM\n" +
      "EXPR_LIST -> EXPR_LIST , EXPR_ITEM\n" +
      "EXPR_ITEM -> str\n" +
      "EXPR_ITEM -> EXPR\n" +
      "EXPR -> SIMPLE EXPR_PRIME\n" +
      "EXPR_PRIME -> RELOP SIMPLE\n" +
      "EXPR_PRIME -> ε\n" +
      "SIMPLE -> TERM SIMPLE_PRIME\n" +
      "SIMPLE_PRIME -> ADDOP TERM SIMPLE_PRIME\n" +
      "SIMPLE_PRIME -> ε\n" +
      "TERM -> FACTOR TERM_PRIME\n" +
      "TERM_PRIME -> MULOP FACTOR TERM_PRIME\n" +
      "TERM_PRIME -> ε\n" +
      "ADDOP -> +\n" +
      "ADDOP -> -\n" +
      "ADDOP -> or\n" +
      "MULOP -> *\n" +
      "MULOP -> /\n" +
      "MULOP -> mod\n" +
      "MULOP -> and\n" +
      "RELOP -> =\n" +
      "RELOP -> <>\n" +
      "RELOP -> <\n" +
      "RELOP -> <=\n" +
      "RELOP -> >=\n" +
      "RELOP -> >\n" +
      "FACTOR -> id\n" +
      "FACTOR -> num\n" +
      "FACTOR -> str\n" + 
      "FACTOR -> char_literal\n" + 
      "FACTOR -> ( EXPR )\n" +
      "FACTOR -> not FACTOR";

  // --- CONSTRUTOR ---
  public AnalisadorSintatico(AnalisadorLexico lexico) {
    this.lexico = lexico;
    inicializarGramatica(); // Lê a string e cria os objetos Production
    gerarTabelaSLR();       // Executa todo o pipeline de criação das tabelas
  }

  // Inicializa a gramatica a partir da string GRAMATICA_TXT
  // Separa Lado Esquerdo (LHS) e Direito (RHS) e identifica terminais/não-terminais
  private void inicializarGramatica() {
    String[] linhas = GRAMATICA_TXT.split("\n");
    for (String linha : linhas) {
      if (linha.trim().isEmpty())
        continue;
      String[] partes = linha.split("->");
      String lhs = partes[0].trim();
      String[] rhsTokens = partes[1].trim().split("\\s+");
      List<String> rhs = new ArrayList<>();

      for (String t : rhsTokens) {
        if (!t.trim().equals("ε")) {
          rhs.add(t);
        }
      }
      gramatica.add(new Production(lhs, rhs));
      naoTerminais.add(lhs);
    }
    for (Production p : gramatica) {
      for (String sym : p.rhs) {
        if (!naoTerminais.contains(sym))
          terminais.add(sym);
      }
    }
    terminais.add("$"); // Adiciona o simbolo de fim de cadeia
  }

  // Calcula o conjunto FIRST para todos os não terminais.
  // FIRST(X) é o conjunto de terminais que podem começar uma string derivada de X.
  private void calcularFirst() {
    for (String nt : naoTerminais)
      first.put(nt, new HashSet<>());
    for (String t : terminais) {
      first.put(t, new HashSet<>());
      first.get(t).add(t);
    }
    boolean mudou = true;
    while (mudou) {
      mudou = false;
      for (Production p : gramatica) {
        Set<String> target = first.get(p.lhs);
        int tamanhoAntes = target.size();
        if (p.rhs.isEmpty()) {
          target.add("ε");
        } else {
          boolean todosTemEpsilon = true;
          for (String sym : p.rhs) {
            Set<String> firstSym = first.get(sym);
            if (firstSym == null)
              continue;
            for (String f : firstSym) {
              if (!f.equals("ε"))
                target.add(f);
            }
            if (!firstSym.contains("ε")) {
              todosTemEpsilon = false;
              break;
            }
          }
          if (todosTemEpsilon)
            target.add("ε");
        }
        if (target.size() > tamanhoAntes)
          mudou = true;
      }
    }
  }

  // Calcula o conjunto FOLLOW para todos os não-terminais.
  // FOLLOW(A) é o conjunto de terminais que podem aparecer imediatamente à direita de A.
  // Essencial para o SLR decidir quando fazer uma redução (Reduce).
  private void calcularFollow() {
    for (String nt : naoTerminais)
      follow.put(nt, new HashSet<>());
    follow.get("S'").add("$");
    boolean mudou = true;
    while (mudou) {
      mudou = false;
      for (Production p : gramatica) {
        for (int i = 0; i < p.rhs.size(); i++) {
          String B = p.rhs.get(i);
          if (terminais.contains(B))
            continue;
          Set<String> target = follow.get(B);
          int tamanhoAntes = target.size();
          boolean betaTemEpsilon = true;
          for (int j = i + 1; j < p.rhs.size(); j++) {
            String beta = p.rhs.get(j);
            Set<String> firstBeta = first.get(beta);
            if (firstBeta != null) {
              for (String f : firstBeta) {
                if (!f.equals("ε"))
                  target.add(f);
              }
              if (!firstBeta.contains("ε")) {
                betaTemEpsilon = false;
                break;
              }
            }
          }
          if (betaTemEpsilon)
            target.addAll(follow.get(p.lhs));
          if (target.size() > tamanhoAntes)
            mudou = true;
        }
      }
    }
  }

  // Calcula o FECHO (Closure) de um conjunto de itens.
  // Se existe um item A -> . B beta, todos as produções de B (B -> . gama)
  // devem ser adicionadas ao conjunto.
  private Set<Item> closure(Set<Item> itens) {
    Set<Item> fecho = new HashSet<>(itens);
    boolean mudou = true;
    while (mudou) {
      mudou = false;
      Set<Item> novos = new HashSet<>();
      for (Item item : fecho) {
        Production p = gramatica.get(item.productionIndex);
        if (item.dotPosition < p.rhs.size()) {
          String B = p.rhs.get(item.dotPosition);
          if (naoTerminais.contains(B)) {
            for (int i = 0; i < gramatica.size(); i++) {
              if (gramatica.get(i).lhs.equals(B)) {
                Item novoItem = new Item(i, 0);
                if (!fecho.contains(novoItem))
                  novos.add(novoItem);
              }
            }
          }
        }
      }
      if (!novos.isEmpty()) {
        if (fecho.addAll(novos))
          mudou = true;
      }
    }
    return fecho;
  }

  // Calcula a transição (GOTO) de um estado para outro dado um simbolo.
  // Move o ponto (.) para a direita sobre o simbolo lido.
  private Set<Item> gotoEstado(Set<Item> itens, String simbolo) {
    Set<Item> move = new HashSet<>();
    for (Item item : itens) {
      Production p = gramatica.get(item.productionIndex);
      if (item.dotPosition < p.rhs.size()) {
        if (p.rhs.get(item.dotPosition).equals(simbolo)) {
          move.add(new Item(item.productionIndex, item.dotPosition + 1));
        }
      }
    }
    return closure(move);
  }

  // Constrói a coleção canônica de conjuntos de itens LR(0).
  // Isso define todos os estados possiveis do autômato e as transições entre eles.
  private void construirColecaoCanonica() {
    Set<Item> inicial = new HashSet<>();
    inicial.add(new Item(0, 0)); // Estado inicial S' -> . S
    estados.add(closure(inicial));
    boolean mudou = true;
    while (mudou) {
      mudou = false;
      for (int i = 0; i < estados.size(); i++) {
        Set<Item> I = estados.get(i);
        Set<String> simbolosParaIr = new HashSet<>();
        // Descobre quais simbolos causam transição a partir do estado atual
        for (Item item : I) {
          Production p = gramatica.get(item.productionIndex);
          if (item.dotPosition < p.rhs.size()) {
            simbolosParaIr.add(p.rhs.get(item.dotPosition));
          }
        }
        // Gera os novos estados
        for (String x : simbolosParaIr) {
          Set<Item> proximoI = gotoEstado(I, x);
          if (!proximoI.isEmpty() && !estados.contains(proximoI)) {
            estados.add(proximoI);
            mudou = true;
          }
        }
      }
    }
  }

  // Preenche as tabelas ACTION e GOTO.
  // Action define se fazemos Shift, Reduce, Accept ou Erro.
  // Goto define a navegação entre estados após uma redução de não-terminal.
  private void preencherTabelas() {
    for (int i = 0; i < estados.size(); i++) {
      actionTable.put(i, new HashMap<>());
      gotoTable.put(i, new HashMap<>());
      Set<Item> I = estados.get(i);
      for (Item item : I) {
        Production p = gramatica.get(item.productionIndex);
        
        // Caso 1: Item do tipo [A -> α . a β] (Shift)
        if (item.dotPosition < p.rhs.size()) {
          String a = p.rhs.get(item.dotPosition);
          if (terminais.contains(a)) {
            Set<Item> proximo = gotoEstado(I, a);
            int j = estados.indexOf(proximo);
            if (j != -1)
              actionTable.get(i).put(a, "s" + j); // 's' indica Shift para estado j
          }
        } else {
          // Caso 2: Item do tipo [A -> α .] (Reduce ou Accept)
          if (p.lhs.equals("S'")) {
            actionTable.get(i).put("$", "acc"); // Aceitação
          } else {
            // No algoritmo SLR, reduzimos apenas se o próximo token da entrada
            // estiver no conjunto FOLLOW do lado esquerdo da produção.
            for (String a : follow.get(p.lhs)) {
              actionTable.get(i).put(a, "r" + item.productionIndex); // 'r' indica Reduce pela regra nº index
            }
          }
        }
      }
      // Preenche a tabela GOTO para os não-terminais
      for (String nt : naoTerminais) {
        Set<Item> proximo = gotoEstado(I, nt);
        int j = estados.indexOf(proximo);
        if (j != -1)
          gotoTable.get(i).put(nt, j);
      }
    }
  }

  // Método orquestrador que chama as etapas de preparação
  private void gerarTabelaSLR() {
    calcularFirst();
    calcularFollow();
    construirColecaoCanonica();
    preencherTabelas();
  }

  // -- MÉTODO PRINCIPAL DE ANaLISE SINTaTICA ---
  // Executa o algoritmo de parsing usando uma pilha e as tabelas geradas.
  public void analisar() {
    logExecucao.clear();
    lexico.analisar(); // Chama o analisador léxico primeiro
    
    // Pega os tokens do analisador léxico e adiciona-los numa lista de processamento
    List<Token> tokens = lexico.getTokensEncontrados();
    List<Token> tokensProcessamento = new ArrayList<>(tokens);
    tokensProcessamento.add(new Token("$", Token.TokenTipo.FIM)); // Adiciona delimitador de fim

    Stack<Integer> pilha = new Stack<>();
    pilha.push(0); // Empilha estado inicial
    int ip = 0;    // Ponteiro de instrução (token atual)
    int passoContador = 1;

    // Loop principal do analisador sintatico
    while (true) {
      if (pilha.isEmpty())
        break;
      
      int s = pilha.peek(); // Topo da pilha (estado atual)
      Token tokenAtual = tokensProcessamento.get(ip);
      String a = converterTokenParaTerminal(tokenAtual); // Converte token concreto em terminal da gramatica
      
      // Consulta a tabela de ação
      String acao = actionTable.get(s).get(a);

      // Registra o passo para exibição na GUI
      logExecucao.add(new LogPasso(
          passoContador++,
          pilha.toString(),
          tokenAtual.getLexema() + " (" + a + ")",
          acao == null ? "ERRO" : acao));

      if (acao == null)
        break; // Erro sintatico (nenhuma ação definida na tabela)

      if (acao.startsWith("s")) {
        // Ação SHIFT: Empilha o novo estado e avança o token
        int proximoEstado = Integer.parseInt(acao.substring(1));
        pilha.push(proximoEstado);
        ip++;
      } else if (acao.startsWith("r")) {
        // Ação REDUCE: Desempilha itens da regra e faz GOTO
        int indiceProd = Integer.parseInt(acao.substring(1));
        Production prod = gramatica.get(indiceProd);
        
        // Remove da pilha tantos estados quanto o tamanho do lado direito da regra
        for (int k = 0; k < prod.rhs.size(); k++)
          pilha.pop();
          
        if (pilha.isEmpty())
          break;
          
        // Consulta GOTO com o estado que ficou no topo e o LHS da regra reduzida
        int t = pilha.peek();
        Integer proximoGoto = gotoTable.get(t).get(prod.lhs);
        if (proximoGoto == null)
          break;
        pilha.push(proximoGoto);
      } else if (acao.equals("acc")) {
        break; // Sucesso na analise
      }
    }
  }

  // --- MÉTODO PARA MAPEAMENTO DE TOKENS ---
  // Traduz os tokens gerados pelo Scanner para os terminais esperados pela Gramatica
  private String converterTokenParaTerminal(Token t) {
    if (t.getTipo() == Token.TokenTipo.IDENTIFICADOR)
      return "id"; // Identificador (ex: variavel, funcao)
    if (t.getTipo() == Token.TokenTipo.NUMERO_INTEIRO || t.getTipo() == Token.TokenTipo.NUMERO_REAL)
      return "num"; // Literal Numérico (ex: 123, 45.67)
    if (t.getTipo() == Token.TokenTipo.STRING)
      return "str"; // Literal de String (ex: "texto")
    if (t.getTipo() == Token.TokenTipo.CHAR)
      return "char_literal"; // Literal de Char (ex: 'A')

    // Para palavras reservadas (incluindo "STRING" e "CHAR" tipos) e operadores
    if (t.getTipo() == Token.TokenTipo.PALAVRA_RESERVADA || t.getTipo() == Token.TokenTipo.OPERADOR_LOGICO)
      return t.getLexema().toLowerCase();

    return t.getLexema().toLowerCase();
  }

  // --- GETTERS ---
  // Métodos para expor os dados internos para a interface grafica
  public List<LogPasso> getLogExecucao() {
    return logExecucao;
  }

  public Map<Integer, Map<String, String>> getActionTable() {
    return actionTable;
  }

  public Map<Integer, Map<String, Integer>> getGotoTable() {
    return gotoTable;
  }

  public Set<String> getTerminais() {
    return terminais;
  }

  public Set<String> getNaoTerminais() {
    return naoTerminais;
  }

  public int getNumeroEstados() {
    return estados.size();
  }
}