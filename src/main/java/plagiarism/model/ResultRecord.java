package plagiarism.model;

// One row of the "results" database table, as a Java object (JDBC object mapping).
public class ResultRecord {
    private final int id;
    private final String docA;
    private final String docB;
    private final double score;
    private final String verdict;

    public ResultRecord(int id, String docA, String docB, double score, String verdict) {
        this.id = id;
        this.docA = docA;
        this.docB = docB;
        this.score = score;
        this.verdict = verdict;
    }

    public int getId() { return id; }
    public String getDocA() { return docA; }
    public String getDocB() { return docB; }
    public double getScore() { return score; }
    public String getVerdict() { return verdict; }

    @Override
    public String toString() {
        return String.format("#%d  %s vs %s = %.1f%%  [%s]", id, docA, docB, score, verdict);
    }
}
