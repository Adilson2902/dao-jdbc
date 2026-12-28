# Conexão com banco de dados via JDBC

**Java · Persistência**

Módulo de infraestrutura para abrir e encerrar uma conexão JDBC. A classe DB carrega propriedades e converte falhas do driver em exceções da aplicação.

## Transações com conexão exclusiva

O método `DB.inTransaction` confirma a operação ao retornar e tenta revertê-la em caso de erro. A conexão fecha depois da execução e a exceção original guarda uma eventual falha de rollback. Use a conexão recebida apenas dentro da operação.

Use `javac -encoding UTF-8 -d out -sourcepath src test/ConexaoTeste.java && java -ea -cp out ConexaoTeste` para executar a suíte local.

## Por onde começar

- [src/db/DB.java](./src/db/DB.java)
- [src/db/DbException.java](./src/db/DbException.java)
- [src/db/DbIntegrityException.java](./src/db/DbIntegrityException.java)

## Execução local

```bash
javac -d out src/db/*.java
```

## Como conferir

O módulo não tem método `main`. Para integrá-lo, adicione o driver JDBC ao classpath e use uma cópia local de `db.properties` com `dburl` e credenciais descartáveis. Não envie dados de acesso ao Git. Verifique o fechamento da conexão ao encerrar a aplicação.

## Ciclo de vida JDBC

Reproduza uma sequência de operações e localize transações pendentes, falhas e recursos que ficaram abertos.

Baixe o repositório e abra [o painel local](ciclo-jdbc/index.html) no navegador. O exemplo já vem preenchido. Um evento por linha. Use abrir, obter, iniciar, preparar ID, consultar ID, liberar ID, fechar ID, confirmar, reverter, falha ou encerrar. Nunca cole dados de conexão. Use **Fixar referência**, altere os parâmetros e clique em **Analisar** para comparar os indicadores.

Modelo didático de uma conexão compartilhada com um resultado por comando. A simulação rejeita encerrar com transação aberta e permite desfazer uma transação após falha. Até 500 eventos. A análise roda localmente e não altera a aplicação. Use dados fictícios. O CSV respeita a busca e a ordenação. O JSON inclui toda a entrada e os parâmetros.

Para testar o cálculo com Node.js 18 ou superior, execute `node --test ciclo-jdbc/ciclo-jdbc.test.cjs`.
