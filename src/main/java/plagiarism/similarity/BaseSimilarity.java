package plagiarism.similarity;

// ABSTRACT class: cannot be created with "new". It keeps the shared "name" part,
// subclasses must write their own calculate() (inheritance + abstraction).
public abstract class BaseSimilarity implements Similarity {
    private final String name;

    public BaseSimilarity(String name) {
        this.name = name;
    }

    @Override
    public String getName() {
        return name;
    }

    // not written here -> every subclass must override it
    @Override
    public abstract double calculate(java.util.Map<String, Integer> a, java.util.Map<String, Integer> b);
}
