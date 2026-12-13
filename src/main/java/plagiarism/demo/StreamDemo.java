package plagiarism.demo;

import plagiarism.model.Pair;
import plagiarism.util.Helper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Lambda expressions, functional interfaces, method references, Stream API and generics.
public class StreamDemo {

    // Our own functional interface: exactly ONE abstract method, so a lambda can implement it.
    @FunctionalInterface
    interface Scorer {
        int score(String word);
    }

    public static void run() {
        System.out.println("\n===== LAMBDAS, STREAMS, GENERICS =====");

        // --- Lambda syntax: (parameters) -> body ---
        Runnable noParameters = () -> System.out.println("  lambda with no parameters");
        noParameters.run();
        Function<Integer, Integer> square = n -> n * n;                  // one parameter
        BiFunction<Integer, Integer, Integer> add = (x, y) -> x + y;     // two parameters
        Predicate<String> isLong = word -> word.length() > 4;            // returns boolean
        Supplier<String> hello = () -> "hello";                          // gives a value
        Consumer<String> shout = text -> System.out.println("  " + text.toUpperCase());   // takes a value
        Scorer vowels = word -> word.replaceAll("[^aeiou]", "").length();   // our own interface
        System.out.println("  square(5) = " + square.apply(5) + ", add(2,3) = " + add.apply(2, 3)
                + ", isLong(\"banana\") = " + isLong.test("banana") + ", vowels(\"banana\") = " + vowels.score("banana"));
        shout.accept(hello.get());

        // --- Method references: a short way to write a lambda that only calls one method ---
        List<String> words = Arrays.asList("solar", "energy", "solar", "panel", "energy", "roof", "sun", "power");
        words.forEach(w -> { });                                          // lambda
        System.out.print("  method reference System.out::print -> ");
        words.stream().limit(3).forEach(System.out::print);               // object::method
        System.out.println();
        System.out.println("  String::length -> " + words.stream().map(String::length).collect(Collectors.toList()));

        // --- Stream pipeline: source -> intermediate operations -> terminal operation ---
        List<String> result = words.stream()          // source
                .filter(w -> w.length() > 3)          // keep long words
                .map(String::toUpperCase)             // change every word
                .distinct()                           // remove duplicates
                .sorted()                             // A-Z
                .skip(1)                              // skip the first one
                .limit(3)                             // take at most 3
                .collect(Collectors.toList());        // terminal operation: runs the pipeline
        System.out.println("  filter-map-distinct-sorted-skip-limit: " + result);

        // --- Laziness: nothing runs until a terminal operation is called ---
        Stream<String> lazy = words.stream().filter(w -> {
            System.out.println("  (checking " + w + ")");
            return w.startsWith("s");
        });
        System.out.println("  stream created, nothing checked yet");
        System.out.println("  first word starting with s: " + lazy.findFirst().get() + "  (it stopped early)");

        System.out.println("  count of words > 4 letters: " + words.stream().filter(isLong).count());

        // --- Generics: type safety + diamond operator <> ---
        List<Pair<String, Integer>> pairs = new ArrayList<>();            // diamond: type is guessed
        pairs.add(new Pair<>("solar", 2));
        pairs.add(new Pair<>("energy", 2));
        // pairs.add("text");   <- compile ERROR: generics catch the mistake before the program runs
        System.out.println("  Pair list: " + pairs);

        List<Integer> integers = Arrays.asList(3, 9, 4);
        List<Double> doubles = Arrays.asList(1.5, 2.5);
        System.out.println("  max (bounded <T extends Comparable>): " + Helper.findMax(integers)
                + ", " + Helper.findMax(Arrays.asList("pear", "apple")));
        System.out.println("  average (<? extends Number>): " + Helper.average(integers) + ", " + Helper.average(doubles));
        List<Number> numbers = new ArrayList<>();
        Helper.addNumbers(numbers, 3);                                    // <? super Integer>
        System.out.println("  addNumbers into List<Number>: " + numbers);
    }
}
