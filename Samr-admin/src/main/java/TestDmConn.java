import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * @author zzxw
 * @since 2026/5/12 16:29
 */
public class TestDmConn {


    public static void main(String[] args) {
        String url = "jdbc:dm://localhost:5236?currentSchema=RY-VUE";
        String user = "XXGK";
        String password = "DMxxgk2026";

        try {
            // 加载驱动
            Class.forName("dm.jdbc.driver.DmDriver");

            // 测试连接
            Connection conn = DriverManager.getConnection(url, user, password);
            System.out.println("连接成功！");
            conn.close();
        } catch (ClassNotFoundException e) {
            System.out.println("驱动未找到：" + e.getMessage());
        } catch (SQLException e) {
            System.out.println("连接失败：" + e.getMessage());
            e.printStackTrace();
        }
    }
}
