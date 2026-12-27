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
        public boolean acceptsURL(String url) { return "jdbc:teste:local".equals(url); }
        public Connection connect(String url, Properties props) {
            if (!acceptsURL(url)) return null;
            assert !props.containsKey("dburl");
            boolean[] closed = {false};
            return (Connection) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{Connection.class}, (proxy, method, argumentos) -> {
                        switch (method.getName()) {
                        case "close": closed[0] = true; return null;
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
        Driver driver = new DriverLocal();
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
