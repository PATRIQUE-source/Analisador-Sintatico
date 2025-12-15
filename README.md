# Analisador Léxico e Sintático

Trabalho para a disciplina de Compiladores — Curso de Ciência da Computação, UESB.

Autores:
- Patrique Rodrigues
- Luan Lélis

Descrição
- Projeto em Java que implementa um analisador léxico e sintático simples.
- Inclui interface gráfica (FXML) e estrutura básica de tabela de símbolos e tokens.

Arquivos principais
- `AnalisadorLexico.java` — analisador léxico
- `AnalisadorSintatico.java` — analisador sintático
- `TabelaSimbolos.java` — estrutura de tabela de símbolos
- `Token.java` — definição de token
- `Interface.fxml` — layout da interface gráfica
- `InterfaceController.java` — controller da interface
- `Principal.java` — classe principal para executar o programa
- `DarkTheme.css` — estilo para a interface

Requisitos
- Java 8 ou superior
- Ambiente com suporte a JavaFX (se necessário para sua JDK)

Como compilar e executar (linha de comando)
1. Compile todos os arquivos Java:

```bash
javac *.java
```

2. Execute a aplicação:

```bash
java Principal
```

Observações
- Se sua JDK não incluir JavaFX, execute a aplicação em um ambiente que suporte JavaFX (IDE como IntelliJ/NetBeans ou JDK com JavaFX separado).
- A interface usa `Interface.fxml`; garanta que o arquivo esteja no mesmo diretório ao executar.

Sugestões de melhorias
- Melhorar a cobertura de testes (unitários) para o analisador léxico e sintático
- Adicionar suporte a mais construções da linguagem alvo
- Gerar mensagens de erro mais detalhadas e relatórios de análise

Contato
- Patrique Rodrigues — (incluir email, se desejar)
- Luan Lélis — (incluir email, se desejar)

Licença
- Use conforme instruções do professor / da disciplina.
