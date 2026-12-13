package plagiarism.demo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

// Which collection should I use? A short tour with a small record-management problem (students).
public class CollectionDemo {

    // A record. Comparable = natural order (here: highest marks first).
    static class Student implements Comparable<Student> {
        final String name;
        final int marks;

        Student(String name, int marks) {
            this.name = name;
            this.marks = marks;
        }

        @Override
        public int compareTo(Student other) {
            return Integer.compare(other.marks, this.marks);
        }

        @Override
        public String toString() {
            return name + "(" + marks + ")";
        }
    }

    public static void run() {
        System.out.println("\n===== COLLECTIONS =====");
        List<String> words = Arrays.asList("pear", "apple", "pear", "fig", "banana", "apple");

        // LISTS keep order and allow duplicates.
        List<String> arrayList = new ArrayList<>(words);     // fast get(i); slow insert at the front
        LinkedList<String> linkedList = new LinkedList<>(words);   // fast add/remove at both ends
        linkedList.addFirst("first");
        linkedList.removeLast();
        System.out.println("  ArrayList : " + arrayList + "  get(2) = " + arrayList.get(2));
        System.out.println("  LinkedList: " + linkedList);

        // SETS: no duplicates. The difference is only the ORDER.
        Set<String> hashSet = new HashSet<>(words);          // no order, fastest
        Set<String> linkedSet = new LinkedHashSet<>(words);  // insertion order
        Set<String> treeSet = new TreeSet<>(words);          // sorted A-Z
        System.out.println("  HashSet       : " + hashSet);
        System.out.println("  LinkedHashSet : " + linkedSet);
        System.out.println("  TreeSet       : " + treeSet + "  first = " + ((TreeSet<String>) treeSet).first());

        // MAPS: key -> value (word count). Same difference in ORDER.
        Map<String, Integer> hashMap = new HashMap<>();
        Map<String, Integer> linkedMap = new LinkedHashMap<>();
        Map<String, Integer> treeMap = new TreeMap<>();
        for (String w : words) {
            hashMap.merge(w, 1, Integer::sum);
            linkedMap.merge(w, 1, Integer::sum);
            treeMap.merge(w, 1, Integer::sum);
        }
        System.out.println("  HashMap       : " + hashMap);
        System.out.println("  LinkedHashMap : " + linkedMap);
        System.out.println("  TreeMap       : " + treeMap);

        // QUEUE (first in, first out), DEQUE (both ends / stack), PRIORITY QUEUE (smallest first).
        Queue<String> queue = new LinkedList<>();
        queue.offer("job1"); queue.offer("job2");
        System.out.println("  Queue poll    : " + queue.poll() + ", left " + queue);
        Deque<String> stack = new ArrayDeque<>();
        stack.push("page1"); stack.push("page2");
        System.out.println("  Deque as stack: pop = " + stack.pop() + ", peek = " + stack.peek());
        Queue<Integer> priority = new PriorityQueue<>(Arrays.asList(5, 1, 4, 2));
        StringBuilder order = new StringBuilder();
        while (!priority.isEmpty()) {
            order.append(priority.poll()).append(' ');
        }
        System.out.println("  PriorityQueue : " + order.toString().trim());

        // ITERATOR (forward, can remove) and LISTITERATOR (both ways, can set/add).
        List<Student> students = new ArrayList<>(Arrays.asList(
                new Student("Asha", 72), new Student("Ravi", 35), new Student("Meena", 88), new Student("Karan", 35)));
        Iterator<Student> it = students.iterator();
        while (it.hasNext()) {
            if (it.next().marks < 40) {
                it.remove();                                // remove the failed students safely
            }
        }
        System.out.println("  after Iterator.remove: " + students);
        ListIterator<Student> li = students.listIterator(students.size());
        StringBuilder backwards = new StringBuilder();
        while (li.hasPrevious()) {
            backwards.append(li.previous()).append(' ');
        }
        System.out.println("  ListIterator backwards: " + backwards.toString().trim());

        // COMPARABLE and COMPARATOR + Collections utility methods.
        students.add(new Student("Zoya", 72));
        Collections.sort(students);                         // natural order: Comparable
        System.out.println("  sorted (Comparable) : " + students);
        students.sort(Comparator.comparing((Student s) -> s.name));   // Comparator: by name
        System.out.println("  sorted by name      : " + students);
        students.sort(Comparator.comparingInt((Student s) -> s.marks).thenComparing(s -> s.name));
        System.out.println("  marks, then name    : " + students);

        List<Integer> numbers = new ArrayList<>(Arrays.asList(4, 8, 15, 16, 23, 42, 8));
        System.out.println("  max/min      : " + Collections.max(numbers) + " / " + Collections.min(numbers));
        System.out.println("  frequency of 8: " + Collections.frequency(numbers, 8));
        Collections.reverse(numbers);
        Collections.swap(numbers, 0, 1);
        System.out.println("  reverse+swap : " + numbers);
        Collections.sort(numbers);
        System.out.println("  binarySearch(23) in sorted list: index " + Collections.binarySearch(numbers, 23));
        List<Integer> readOnly = Collections.unmodifiableList(numbers);
        try {
            readOnly.add(1);
        } catch (UnsupportedOperationException e) {
            System.out.println("  unmodifiableList cannot be changed (UnsupportedOperationException)");
        }
    }
}
