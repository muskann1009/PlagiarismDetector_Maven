package plagiarism.util;

import java.util.List;

// Generic METHODS. <T> is a type parameter, so one method works for many types (type safety).
public class Helper {

    // Bounded type: T must be Comparable, so we can use compareTo().
    public static <T extends Comparable<T>> T findMax(List<T> list) {
        T best = list.get(0);
        for (T item : list) {
            if (item.compareTo(best) > 0) {
                best = item;
            }
        }
        return best;
    }

    // Unbounded wildcard <?>: a list of "anything", we can only read items as Object.
    public static void printAll(String title, List<?> list) {
        System.out.println(title);
        for (Object item : list) {
            System.out.println("   " + item);
        }
    }

    // Upper bounded wildcard <? extends Number>: works for List<Integer>, List<Double>, ...
    public static double average(List<? extends Number> numbers) {
        if (numbers.isEmpty()) return 0;
        double sum = 0;
        for (Number n : numbers) {
            sum += n.doubleValue();
        }
        return sum / numbers.size();
    }

    // Lower bounded wildcard <? super Integer>: a list that can HOLD Integers (Integer, Number, Object).
    public static void addNumbers(List<? super Integer> target, int howMany) {
        for (int i = 1; i <= howMany; i++) {
            target.add(i);
        }
    }
}
