// javac -d out -sourcepath src test/ConexaoTeste.java && java -ea -cp out ConexaoTeste
import db.DB;
import db.DbException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.util.Collections;
import java.util.Properties;
import java.util.logging.Logger;

public class ConexaoTeste {
    private static class DriverLocal implements Driver {
        int commits, rollbacks, closes;
        boolean failRollback;
        public boolean acceptsURL(String url) { return "jdbc:teste:local".equals(url); }
        public Connection connect(String url, Properties props) {
            if (!acceptsURL(url)) return null;
            assert !props.containsKey("dburl");
            boolean[] closed = {false};
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, argumentos) -> {
                        switch (method.getName()) {
                        case "close": closes++; closed[0] = true; return null;
                        case "setAutoCommit": assert Boolean.FALSE.equals(argumentos[0]); return null;
                        case "commit": commits++; return null;
                        case "rollback":
                            rollbacks++;
                            if (failRollback) throw new java.sql.SQLException("rollback");
                            return null;
                        case "isClosed": return closed[0];
                        default: throw new UnsupportedOperationException(method.getName());
                        }
                    });
        }
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties props) { return new DriverPropertyInfo[0]; }
        public int getMajorVersion() { return 1; }
        public int getMinorVersion() { return 0; }
        public boolean jdbcCompliant() { return false; }
        public Logger getParentLogger() { return Logger.getGlobal(); }
    }

    public static void main(String[] args) throws Exception {
        DriverLocal driver = new DriverLocal();
        Path file = Files.createTempFile("jdbc-local-", ".properties");
        String previous = System.getProperty("db.config");
        try {
            DriverManager.registerDriver(driver);
            System.setProperty("db.config", file.toString());
            try { DB.getConnection(); throw new AssertionError("Configuração vazia"); }
            catch (DbException esperado) { assert esperado.getMessage().contains("dburl"); }
            Files.write(file, Collections.singletonList("dburl=jdbc:teste:local"));
            Connection a = DB.getConnection();
            assert DB.getConnection() == a;
            int value = DB.inTransaction(c -> { assert c != a; return 5; });
            assert value == 5 && driver.commits == 1 && driver.closes == 1;
            try {
                DB.inTransaction(c -> { throw new IllegalStateException("cancelada"); });
                throw new AssertionError();
            } catch (IllegalStateException expected) { assert driver.rollbacks == 1; }
            driver.failRollback = true;
            try {
                DB.inTransaction(c -> { throw new java.sql.SQLException("original"); });
                throw new AssertionError();
            } catch (DbException expected) {
                assert expected.getCause().getMessage().equals("original");
                assert expected.getCause().getSuppressed().length == 1;
            }
            assert driver.commits == 1 && driver.rollbacks == 2 && driver.closes == 3;
            assert !a.isClosed() && DB.getConnection() == a;
            DB.closeConnection();
            DB.closeConnection();
            assert a.isClosed();
            Connection b = DB.getConnection();
            assert b != a && !b.isClosed();
            b.close();
            assert DB.getConnection() != b;
            DB.closeStatement(null);
            DB.closeResultSet(null);
        } finally {
            DB.closeConnection();
            DriverManager.deregisterDriver(driver);
            if (previous == null) System.clearProperty("db.config");
            else System.setProperty("db.config", previous);
            Files.deleteIfExists(file);
        }
    }
}
