package com.octaaware.debug;

import com.octaaware.db.DatabaseService;
import java.sql.SQLException;
import java.util.Map;

public class SummaryInspector {
    public static void main(String[] args) throws SQLException {
        DatabaseService db = DatabaseService.getInstance();
        db.initDatabase();
        Map<String, String> summary = db.getDashboardSummary();
        System.out.println(summary);
    }
}
