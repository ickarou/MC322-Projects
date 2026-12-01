# Mudanças em relação às Atividades 2 e 3

Este documento lista o que mudou entre o projeto das Atividades 2 e 3 (tabela de funções F1 a F50 e diagrama UML) e a implementação final, com o motivo de cada mudança. O diagrama atualizado está em [`docs/uml/estudai-uml.svg`](uml/estudai-uml.svg) (também em PNG e PDF). Ele foi gerado a partir do código compilado, então mostra exatamente as classes, os atributos e os métodos que existem.

As funções F1 a F50 foram todas implementadas. As mudanças abaixo são de dois tipos: regras que ficaram mais precisas (seção 1) e decisões de projeto que melhoraram as classes sem mudar o que o usuário pode fazer (seções 2 e 3).

## 1. Regras (funções)

| Função | Na Atividade 2 | Na versão final | Motivo |
|---|---|---|---|
| F29 (exame) | Média final padrão = (média + exame) ÷ 2 | (média + exame) ÷ 2, mas quem passa no exame fica com a média de aprovação (5,0). Ex.: média 4 e exame 9 → 5,0. Quem não passa fica com o valor calculado (média 3 e exame 5 → 4,0) | É a regra da Unicamp. Uma fórmula de exame personalizada continua valendo sem esse limite, como pedia a F29 |
| F32 (registrar falta) | Data dentro do semestre e número de aulas maior que 0 | Data dentro do semestre **e** num dia da semana em que a disciplina tem aula, e de 1 a 12 horas-aula por registro. No calendário, os outros dias ficam desabilitados | Evita faltas registradas por engano em dias sem aula ou com um número de aulas impossível num dia |
| F27 (regra personalizada) | Fórmula com as siglas | Também aceita potência (`P1^2`), a fórmula do exame usa as variáveis `MEDIA` e `EXAME`, e as duas fórmulas podem ser montadas por botões, como numa calculadora | Pedido de uso: fórmulas de professores com quadrado e regras de exame como `min(5, (MEDIA + EXAME) / 2)` |
| F30 e F31 (médias mínimas) | 5,0 para aprovação e 2,5 para exame | Continuam sendo o padrão, mas podem ser alteradas na aba Notas. A tela avisa quando estão diferentes do padrão da Unicamp | Permite usar o programa com regras de outras instituições |
| F41 (antecedência) | Inteiro maior que 0 | Inteiro de 1 a 60 | Um limite superior evita valores sem sentido (avisos com anos de antecedência) |
| F14 (prova substitutiva) | Prova pode ser substitutiva de outra | A substitutiva tem peso 0 e, quando recebe nota, entra no lugar da prova substituída na média | Deixa explícito como a substitutiva entra no cálculo |
| F14 (sigla) | Provas e trabalhos têm sigla | A sigla precisa ser única na disciplina e ter só letras, números e sublinhado, começando por letra (`DadoInvalidoException`) | A sigla é o nome da nota nas fórmulas de média: duas iguais ou com símbolos deixariam a fórmula ambígua |
| F15 (editar atividade) | Ao mudar o prazo, a mesma validação do cadastro | Igual, e a edição confere todos os campos antes de mudar qualquer um | Se um campo estiver errado, nenhum outro fica alterado pela metade |
| F16 (remover atividade) | Remove a atividade com checklist e nota | Igual, mas uma avaliação usada pela fórmula personalizada da média não pode ser removida (`FormulaInvalidaException`) | Removê-la deixaria a fórmula com uma sigla que não existe |
| F9 (trancar) | Trancar até a data limite | Também é possível destrancar (desfazer o trancamento). É recusado se, enquanto a disciplina estava trancada, outra ocupou o horário dela (`ConflitoDeHorarioException`) | Permite corrigir um trancamento feito por engano |

## 2. Classes do modelo

| Antes (UML das Atividades 2 e 3) | Agora | Motivo |
|---|---|---|
| `Atividade` guardava `status` e tinha `verificarAtraso(hoje)` | O status é calculado na hora por `getStatus(hoje)`; só fica guardado se o usuário marcou como concluída (`concluida`) | Um status guardado ficava desatualizado: a atividade só virava "atrasada" se alguém chamasse `verificarAtraso`. Calculado, nunca fica errado (F17, F20) |
| `calcularProgresso()` abstrato em cada tipo de atividade | `calcularProgresso()` é final em `Atividade` e chama o método abstrato `calcularProgressoParcial()` (padrão Template Method) | A regra "atividade encerrada vale 100%" fica num lugar só |
| `getTipoAtividade()` e `getTipoMaterial()` devolviam `String`; `listarMateriais(String)` | Enums `TipoAtividade` e `TipoMaterial` | O compilador confere os tipos, sem erros de digitação |
| `Notificacao` com `lida`, `dataGeracao` e `marcarComoLida()`; `EstudaiSistema` com a lista `notificacoes` e `atualizarNotificacoes()` | As notificações são geradas na hora por `listarNotificacoes(...)`; só as chaves das dispensadas ficam guardadas (`chavesNotificacoesLidas`). `getDataReferencia()` no lugar de `getDataGeracao()`; `equals` e `hashCode` pela chave | Uma lista guardada ficava velha até alguém "atualizar". Gerada na hora, reflete qualquer mudança nos dados. As dispensadas continuam gravadas e não voltam (F45) |
| Ordem de urgência das notificações só no texto | Constantes `URGENCIA_...` em `Notificacao`, de 5 (sugestão de trancamento) a 1 (próxima aula) | A ordem da F44 fica explícita no código |
| Atividades criadas pelos construtores e depois `Disciplina.adicionarAtividade(a)` | `Disciplina.cadastrarProva`, `cadastrarTrabalho`, `cadastrarLeitura` e `cadastrarProvaSubstitutiva` | A disciplina cria a atividade já ligada a ela e confere as regras (sigla única, soma dos pesos) num lugar só |
| `Avaliavel` com `lancarNota`, `removerNota` e `setPeso` | A interface só tem leitura (`getSigla`, `getNota`, `getPeso`); lançar nota fica em `AtividadeAvaliativa`. `NotaSimulada` virou um `record` | A `NotaSimulada` (usada para calcular a nota necessária) não lança nota; antes ela precisava de métodos que só lançavam exceção |
| Cálculos repetidos em cada regra de média; `calcularNotaNecessaria` implementado em cada uma | Classe `CalculoMedia` com o que é comum (bônus, limite de 0 a 10, busca da nota necessária); `calcularNotaNecessaria` virou método `default` de `RegraMedia` | Remove código repetido nas regras de média |
| `calcularMediaFinalComExame(media, exame)` | `calcularMediaFinalComExame(media, exame, mediaAprovacao)` | Necessário para a regra do exame da F29 |
| — | Nova `MediaGeometrica` | A F27 cita a média geométrica entre as regras pré-definidas |
| Cada estratégia de ordenação implementava `ordenar` | Cada estratégia só define `criterio()` (um `Comparator`); `ordenar` é `default` na interface (concluídas por último, desempate pelo título) | Remove código repetido nas três estratégias |
| `Prova` com `substitutiva: boolean` e `provaSubstituida` | Só `provaSubstituida`; `Disciplina.buscarSubstitutivaDe(prova)` encontra a substitutiva | Dois atributos podiam se contradizer |
| `OperacaoBinaria` com `+ - * /` | Também `^` (potência); o `ParserDeFormula` ganhou o nível `lerPotencia()` | F27 (seção 1) |
| `PastaBiblioteca` sem renomear | `renomearSubpasta`, `resolverCaminho` e `getCaminhoLogico`. O CSV da biblioteca guarda só o nome do arquivo do PDF | Ao renomear um semestre ou uma disciplina, os PDFs vão junto; a pasta de dados pode ser movida sem perder os arquivos |
| `PersistenciaCSV.salvarTudo` gravava direto nos arquivos | Gravação em duas fases (arquivos temporários e depois troca); se a leitura falhou, o programa não grava por cima (`EstudaiSistema.isDadosCarregados()`) | Um erro no meio da gravação não corrompe os dados, e um arquivo com problema não é sobrescrito por dados vazios |
| `EstudaiSistema` | Novos `cadastrarDisciplina`, `editarDisciplina`, `removerDisciplina`, `trancarDisciplina`, `destrancarDisciplina`, `obterSituacao` e `calcularMediaFinal` | A interface gráfica fala com a fachada (padrão Facade), que cuida junto da pasta da disciplina na biblioteca e usa as médias mínimas da `Configuracao` |
| `Configuracao` | Novos `setMediasMinimas`, `getMediaMinimaExame` e `idSemestreAtivo` | Médias mínimas configuráveis e o semestre ativo é lembrado ao reabrir o programa |
| Enums mostravam o nome da constante | Têm `getNome()` ("Em andamento" em vez de `EM_ANDAMENTO`) | Textos legíveis na interface |

## 3. Interface gráfica (pacote `ui`)

No UML das Atividades 2 e 3, as abas apareciam só com `atualizar()` e a `ControladorDeAba` tinha `mostrarErro(EstudaiException)`. Na versão final:

- **`ControladorDeAba`** define `getTitulo()`, `getConteudo()` e `atualizar()`, que cada uma das 8 abas implementa (polimorfismo: o `MainController` trata todas da mesma forma). Os métodos `executar(acao)` e `abrirFormulario(...)` rodam a ação do usuário, mostram qualquer erro numa caixa de alerta (F42) e gravam os dados. A ação é uma interface funcional, `AcaoDoUsuario`.
- **`mostrarErro(Exception)`** passou a aceitar qualquer exceção, e não só `EstudaiException`. Assim, nenhum erro escapa para o usuário como uma falha do programa.
- **Classes auxiliares novas:** `Avisos` (caixas de alerta), `Formulario` (diálogo que continua aberto quando há erro, mostrando o motivo), `Campos` (leitura e formatação de números, datas e horas), `Tabelas` (criação das tabelas) e `Opcao` (um `record` para as opções das listas de escolha). Elas evitam repetir o mesmo código nas 8 abas.
- **`FaltasController.DiaDoCalendario`** herda de `DateCell` e sobrescreve `updateItem` para desabilitar no calendário os dias sem aula (F32).
- **`MainController`** tem um relógio que atualiza as abas a cada minuto (destaques da grade, notificações).
- **`PainelController`** tem o botão "Ver notificações", que leva à aba de notificações.
- **`EstudaiApp`** tem uma rede de segurança: se algum erro inesperado acontecer fora das ações das abas (por exemplo, ao selecionar uma linha de tabela), ele aparece numa caixa de alerta e o programa continua.

## 4. Testes

Os testes de unidade (JUnit 5) passaram de 289 para 309. Os novos cobrem a média geométrica, a potência nas fórmulas, a regra do exame, a ordem de urgência das notificações, a igualdade de notificações, as faltas só em dia de aula, a edição de atividades (prazo no passado e nada alterado pela metade) e o formato das datas nas mensagens. Alguns testes antigos foram ajustados às regras novas da seção 1, como a média final de quem passa no exame e as faltas registradas em dias de aula.
