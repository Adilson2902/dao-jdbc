package db;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/** Exemplo didático de conexão compartilhada. Não implementa um pool de conexões. */
public class DB {
    private static Connection conn;

    public static synchronized Connection getConnection() {
        try {
            if (conn == null || conn.isClosed()) {
                Properties props = loadProperties();
                String url = props.getProperty("dburl", "").trim();
                if (!url.startsWith("jdbc:")) throw new DbException("Informe uma dburl JDBC válida.");
                props.remove("dburl");
                conn = DriverManager.getConnection(url, props);
            }
            return conn;
        } catch (SQLException e) {
            throw new DbException("Falha ao abrir a conexão JDBC.", e);
        }
    }

    public static synchronized void closeConnection() {
        Connection current = conn;
        conn = null;
        if (current == null) return;
        try {
            current.close();
        } catch (SQLException e) {
            throw new DbException("Falha ao encerrar a conexão JDBC.", e);
        }
    }

    // Use -Ddb.config=/caminho/privado/db.properties para manter a configuração fora do projeto.
    private static Properties loadProperties() {
        String config = System.getProperty("db.config", "db.properties");
        try (FileInputStream stream = new FileInputStream(config)) {
            Properties props = new Properties();
            props.load(stream);
            return props;
        } catch (IOException | IllegalArgumentException e) {
            throw new DbException("Falha ao ler a configuração JDBC.", e);
        }
    }

    public static void closeStatement(Statement st) {
        if (st == null) return;
        try {
            st.close();
        } catch (SQLException e) {
            throw new DbException("Falha ao fechar o comando JDBC.", e);
        }
    }

    public static void closeResultSet(ResultSet rs) {
        if (rs == null) return;
        try {
            rs.close();
        } catch (SQLException e) {
            throw new DbException("Falha ao fechar os resultados JDBC.", e);
        }
    }
}
