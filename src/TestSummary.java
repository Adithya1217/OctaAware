import com.octaaware.db.DatabaseService;
import java.sql.SQLException;
import java.util.Map;

public class TestSummary {
    public static void main(String[] args) throws SQLException {
        DatabaseService.getInstance().initDatabase();
        Map<String, String> summary = DatabaseService.getInstance().getDashboardSummary();
        System.out.println(summary);
    }
}
