# Estudaí

Organizador de estudos em Java: prazos, notas, faltas, grade e materiais da vida acadêmica num lugar só.

Projeto final de MC322A (Programação Orientada a Objetos), Instituto de Computação da Unicamp, 2º semestre de 2026.

| Nome | RA | GitHub |
|---|---|---|
| Eduardo Fernandes Sales Pontes | 270802 | [edubbr](https://github.com/edubbr) |
| Icaro Kwiatkowski Do Amaral | 186535 | [ickarou](https://github.com/ickarou) |
| Lucas Rodrigues Mestre | 248689 | [mestre-l](https://github.com/mestre-l) |
| Nicolas De Carvalho Martins Dos Santos | 282620 | [Nicolas2206](https://github.com/Nicolas2206) |


## Sobre o projeto

A ideia surgiu de um problema que todo mundo do grupo tem: as informações das disciplinas ficam espalhadas entre o grupo do WhatsApp, o Classroom, o caderno e a cabeça de cada um. É assim que um prazo passa batido ou que a gente só percebe que estourou o limite de faltas quando já é tarde.

O Estudaí junta tudo isso num programa só e mostra primeiro o que precisa de atenção. Nele dá para:

- organizar os dados por **semestre**, mantendo o histórico dos anteriores sem misturar com o atual;
- cadastrar as **disciplinas**, com professor, créditos, horários e sala;
- controlar as **atividades** (provas, trabalhos e leituras), com prazo, prioridade, checklist de tópicos ou etapas e progresso;
- lançar as **notas** e escolher a regra de média de cada professor (aritmética, ponderada, geométrica ou uma fórmula personalizada), com bônus, exame e o cálculo de quanto falta tirar para passar;
- registrar as **faltas** e acompanhar o limite de cada disciplina (25% da carga horária);
- ver a **grade semanal**, com destaque para as aulas de hoje e a próxima aula;
- receber **notificações** de prazo próximo, atraso, risco por faltas, próxima aula e sugestão de trancamento;
- guardar os **PDFs** de cada disciplina (livros, apostilas e listas) numa biblioteca organizada por pastas;
- fechar e abrir de novo sem perder nada, porque tudo é salvo em arquivos CSV.

## Como rodar

**Precisa ter:** o JDK 17 ou mais recente (nós usamos o 21). Não precisa instalar o Gradle nem o JavaFX: o Gradle Wrapper já vem no projeto e baixa tudo na primeira vez (por isso a primeira execução precisa de internet e demora um pouco mais).

Dentro da pasta `Projeto Final - Estudai`:

```bash
# Windows
.\gradlew run

# Linux / macOS
./gradlew run
```

Para rodar os testes:

```bash
.\gradlew test        # ou ./gradlew test
```

Uma dica que aprendemos no caminho: rodem pelo `gradlew`, e não pelo botão "Run" do VS Code. O botão não carrega o JavaFX do jeito que o plugin do Gradle carrega, e o programa não abre.

**Onde ficam os dados:** na pasta `estudai-dados`, dentro da pasta do usuário (no Windows, `C:\Users\<seu usuário>\estudai-dados`). Lá ficam os CSVs e a pasta `biblioteca` com as cópias dos PDFs. Para começar do zero, é só fechar o programa e apagar essa pasta. Na próxima vez que abrir, ele cria tudo de novo com um semestre em branco.

## Como usar

O programa abre com 8 abas. O caminho mais natural para começar é:

1. **Semestres e disciplinas:** na primeira vez já existe um semestre em branco. Editem o semestre (ano, número, datas de início e fim e, se quiserem, a data limite de trancamento) e cadastrem as disciplinas com os horários de aula. Cada disciplina pode ser editada, removida ou trancada. O semestre marcado com ★ é o ativo, e as outras abas mostram os dados dele.
2. **Atividades:** cadastro de provas, trabalhos e leituras. Provas e trabalhos têm checklist (tópicos ou etapas) e leituras têm páginas lidas. Dá para filtrar por disciplina, tipo e status, buscar pelo título e trocar a ordenação (por prazo, prioridade ou disciplina) a qualquer momento. Uma prova pode ser marcada como substitutiva de outra.
3. **Notas:** lançamento das notas, regra de média, bônus, exame e médias mínimas. A fórmula personalizada pode ser montada com botões, como numa calculadora, e o programa diz na hora se ela está válida. O painel ao lado mostra a média atual, a situação e quanto falta tirar.
4. **Faltas:** registro das faltas em horas-aula. O calendário só deixa escolher dias em que a disciplina tem aula. A barra muda de cor quando passa de 75% do limite e quando o limite é ultrapassado.
5. **Grade:** a semana em forma de tabela, com a sala. A aula de hoje fica em azul, a que está acontecendo em verde e a próxima em laranja.
6. **Notificações:** os avisos ordenados por urgência ou por data. Os marcados como lidos não voltam, nem depois de fechar o programa. A antecedência dos avisos de prazo (3 dias no começo) também é configurada aqui.
7. **Biblioteca:** pastas por semestre e por disciplina, navegadas como num explorador de arquivos. Dentro da pasta de uma disciplina dá para adicionar um PDF (o programa guarda uma cópia), filtrar por tipo, abrir no leitor do computador, editar e remover.
8. **Início:** o resumo do semestre, com as aulas de hoje, a barra de progresso das atividades, a quantidade de notificações não lidas, os próximos prazos e a situação de cada disciplina.

Disciplinas trancadas continuam guardadas para consulta, mas saem da grade, do início, da lista de atividades (a não ser que se marque "Mostrar trancadas") e das notificações.

Qualquer dado inválido (data fora do semestre, nota maior que 10, horário em conflito, fórmula com sigla que não existe...) aparece numa caixa de alerta explicando o problema, e o programa continua funcionando normalmente.

## Organização do código

O código fica em `src/main/java/br/unicamp/ic/mc322`:

| Pacote | O que tem |
|---|---|
| (raiz) | `EstudaiSistema`, a fachada que a interface usa para tudo |
| `model` | Semestre, disciplina, horário, falta, bônus, configuração e os enums |
| `atividades` | `Atividade` e suas subclasses (`Prova`, `Trabalho`, `Leitura`), checklist |
| `medias` | Regras de média (`RegraMedia` e as implementações) |
| `medias.formula` | O interpretador da fórmula personalizada (parser e árvore de expressão) |
| `ordenacao` | Estratégias de ordenação das atividades |
| `notificacoes` | `Notificacao` e os cinco tipos de aviso |
| `biblioteca` | Pastas e materiais em PDF (`Livro`, `Apostila`, `ListaExercicios`) |
| `persistencia` | Leitura e gravação dos CSVs e a fábrica que recria os objetos |
| `exceptions` | As exceções do projeto |
| `ui` | A interface em JavaFX: a janela, as 8 abas e classes auxiliares |

Os testes ficam em `src/test/java`, com a mesma organização de pacotes.

## Conceitos de POO no projeto

| Exigência do enunciado | Onde está |
|---|---|
| Relacionamentos e polimorfismo | A disciplina é composta por atividades, horários, faltas e bônus; o semestre, por disciplinas. Listas polimórficas: atividades (`Prova`, `Trabalho`, `Leitura`), notificações (5 tipos, cada um com sua mensagem), materiais (3 tipos), nós da fórmula e as 8 abas (`ControladorDeAba`) |
| Pelo menos 1 interface | `Avaliavel`, `RegraMedia`, `EstrategiaOrdenacaoAtividade`, `GeradorDeNotificacoes`, `PersistivelCSV`, além de `Comparable` do Java |
| Pelo menos 2 classes abstratas | `Atividade`, `AtividadeAvaliativa`, `Notificacao`, `MaterialBiblioteca`, `Expressao`, `EstudaiException` e `ControladorDeAba` |
| Pelo menos 1 padrão de projeto | **Strategy** em dois pontos (regra de média de cada disciplina e ordenação das atividades, trocadas em tempo de execução); **Factory** (`FabricaEntidadesCSV` recria o tipo certo de objeto ao ler os arquivos); **Facade** (`EstudaiSistema`); **Interpreter** e **Composite** (a fórmula personalizada vira uma árvore de expressões); **Template Method** (`Atividade.calcularProgresso` e os `toCSV`) |
| Pelo menos 2 exceções próprias | 8 exceções, todas filhas da abstrata `EstudaiException`: `PrazoInvalidoException`, `DadoInvalidoException`, `ConflitoDeHorarioException`, `NotaInvalidaException`, `AtividadeNaoEncontradaException`, `ArquivoCorrompidoException`, `ArquivoPdfInvalidoException` e `FormulaInvalidaException` |
| Arquivos | 11 arquivos CSV (configurações, semestres, disciplinas, regras de média, horários, faltas, atividades com as notas, checklist, bônus, notificações lidas e biblioteca) e a pasta com as cópias dos PDFs. A gravação é feita em duas etapas, para um erro no meio não corromper os dados |
| Interface gráfica | JavaFX, com abas, tabelas, formulários e alertas |
| Testes | 305 testes de unidade com JUnit 5 |

## Documentação

- [Diagrama UML final](docs/uml/estudai-uml.svg) (também em [PNG](docs/uml/estudai-uml.png) e [PDF](docs/uml/estudai-uml.pdf)): mostra todas as classes, com as cores por pacote. Como é grande, vale abrir o SVG ou o PDF e dar zoom.
- [Mudanças em relação às Atividades 2 e 3](docs/MUDANCAS.md): o que mudou entre o planejamento e a versão final, e por quê.

Em relação à Atividade 1, as maiores mudanças (já explicadas na Atividade 2) foram a troca do Swing pelo JavaFX, a organização por semestres, o checklist nas atividades, o bônus, o exame e a fórmula personalizada de média, e o trancamento com a sugestão de trancar quando a reprovação fica inevitável. Da Atividade 2 para a versão final, as funções F1 a F50 foram todas implementadas. Algumas regras ficaram mais precisas (por exemplo, o exame segue a regra da Unicamp e a falta só pode ser registrada em dia de aula) e algumas classes foram reorganizadas. Está tudo detalhado no [MUDANCAS.md](docs/MUDANCAS.md).

## Algumas decisões que valem comentar

- **O status de uma atividade é calculado, não guardado.** No começo a atividade tinha um atributo `status` que precisava ser atualizado na mão, e era fácil ele ficar errado (uma prova vencida continuava "pendente"). Agora só fica guardado se o usuário marcou como concluída, e o resto (pendente, em andamento, atrasada) é calculado na hora.
- **As notificações também são geradas na hora.** Em vez de manter uma lista que precisava ser "atualizada", o programa gera os avisos a partir dos dados sempre que precisa (e a cada minuto, com o programa aberto). O que fica gravado é só a lista das que o usuário já dispensou.
- **A fórmula personalizada é interpretada de verdade.** O texto digitado (por exemplo `(P1 + 2*P2 + max(T1, T2)) / 4`) é transformado numa árvore de objetos (`Numero`, `Variavel`, `OperacaoBinaria`, `Funcao`), e cada nó sabe se calcular. Foi uma das partes mais trabalhosas e uma das que mais usam polimorfismo.
- **Nenhum erro derruba o programa.** Todas as ações das abas passam pelo mesmo método (`ControladorDeAba.executar`), que mostra o erro num alerta e mantém o programa funcionando.
