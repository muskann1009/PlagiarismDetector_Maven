package plagiarism.db;

import plagiarism.model.ComparisonResult;
import plagiarism.model.ResultRecord;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

// JDBC = Java DataBase Connectivity.
//   Your code -> JDBC API (java.sql) -> Driver (sqlite-jdbc jar) -> Database file
// DriverManager finds the driver from the URL ("jdbc:sqlite:...") and gives us a Connection.
// Needs the sqlite-jdbc jar in the lib/ folder (see README). Without it, getConnection() throws
// SQLException ("No suitable driver") and the program just skips the database part.
public class DatabaseHelper {
    private static final String DEFAULT_URL = "jdbc:sqlite:output/plagiarism.db";
    private final String url;

    public DatabaseHelper() {
        this(DEFAULT_URL);
    }

    public DatabaseHelper(String url) {
        this.url = url;
    }

    // Every method opens a Connection inside try-with-resources, so it is ALWAYS closed
    // (Connection, Statement and ResultSet all implement AutoCloseable).

    // CREATE the table (plain Statement is fine: the SQL has no user input).
    public void createTable() throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS results ("
                + "id INTEGER PRIMARY KEY, "
                + "doc_a TEXT NOT NULL, doc_b TEXT NOT NULL, "
                + "cosine REAL, jaccard REAL, phrase_overlap REAL, "
                + "final_score REAL, verdict TEXT)";
        try (Connection con = DriverManager.getConnection(url);
             Statement st = con.createStatement()) {
            st.executeUpdate(sql);
        }
    }

    // CREATE rows (PreparedStatement: "?" is a safe parameter, so SQL injection is not possible).
    // All rows are saved in ONE transaction: either all are saved or none.
    public void saveAll(List<ComparisonResult> results) throws SQLException {
        String sql = "INSERT INTO results (doc_a, doc_b, cosine, jaccard, phrase_overlap, final_score, verdict) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = DriverManager.getConnection(url);
             PreparedStatement ps = con.prepareStatement(sql)) {
            con.setAutoCommit(false);                // start a transaction
            try {
                for (ComparisonResult r : results) {
                    ps.setString(1, r.getDocA());    // parameter binding: position starts at 1
                    ps.setString(2, r.getDocB());
                    ps.setDouble(3, r.getCosine());
                    ps.setDouble(4, r.getJaccard());
                    ps.setDouble(5, r.getPhraseOverlap());
                    ps.setDouble(6, r.getFinalScore());
                    ps.setString(7, r.getVerdict());
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();                      // undo everything if one row fails
                throw e;
            }
        }
    }

    // READ all rows. The ResultSet cursor moves row by row; each row becomes a ResultRecord object.
    public List<ResultRecord> readAll() throws SQLException {
        return query("SELECT id, doc_a, doc_b, final_score, verdict FROM results ORDER BY final_score DESC", -1);
    }

    // READ with a condition: only rows with a final score of at least minScore.
    public List<ResultRecord> readAtLeast(double minScore) throws SQLException {
        return query("SELECT id, doc_a, doc_b, final_score, verdict FROM results "
                + "WHERE final_score >= ? ORDER BY final_score DESC", minScore);
    }

    // minScore < 0 means "no parameter" (we use the same code for both queries).
    private List<ResultRecord> query(String sql, double minScore) throws SQLException {
        List<ResultRecord> rows = new ArrayList<>();
        try (Connection con = DriverManager.getConnection(url);
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (minScore >= 0) {
                ps.setDouble(1, minScore);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {                  // typed getters: getInt, getString, getDouble
                    rows.add(new ResultRecord(rs.getInt("id"), rs.getString("doc_a"),
                            rs.getString("doc_b"), rs.getDouble("final_score"), rs.getString("verdict")));
                }
            }
        }
        return rows;
    }

    // Aggregate query: how many rows are saved?
    public int count() throws SQLException {
        try (Connection con = DriverManager.getConnection(url);
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM results")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // UPDATE a row. executeUpdate() returns how many rows were changed.
    public int updateVerdict(int id, String verdict) throws SQLException {
        String sql = "UPDATE results SET verdict = ? WHERE id = ?";
        try (Connection con = DriverManager.getConnection(url);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, verdict);
            ps.setInt(2, id);
            return ps.executeUpdate();
        }
    }

    // DELETE one row
    public int delete(int id) throws SQLException {
        String sql = "DELETE FROM results WHERE id = ?";
        try (Connection con = DriverManager.getConnection(url);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate();
        }
    }

    // DELETE all rows (used before each fresh run)
    public void clearAll() throws SQLException {
        try (Connection con = DriverManager.getConnection(url);
             Statement st = con.createStatement()) {
            st.executeUpdate("DELETE FROM results");
        }
    }
}
