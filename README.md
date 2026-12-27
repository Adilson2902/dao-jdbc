# Conexão com banco de dados via JDBC

**Java · Persistência**

Módulo de infraestrutura para abrir e encerrar uma conexão JDBC. A classe DB carrega propriedades e converte falhas do driver em exceções da aplicação.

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
