package plagiarism.demo;

// String immutability, the string pool, StringBuilder / StringBuffer and wrapper classes.
public class StringDemo {

    public static void run() {
        System.out.println("\n===== STRINGS AND WRAPPER CLASSES =====");

        // --- String pool ---
        String a = "java";                    // literal -> stored in the string pool
        String b = "java";                    // same literal -> the SAME pooled object
        String c = new String("java");        // new -> a separate object on the heap
        System.out.println("  a == b       : " + (a == b));            // true  (same object)
        System.out.println("  a == c       : " + (a == c));            // false (different objects)
        System.out.println("  a.equals(c)  : " + a.equals(c));         // true  (same characters)
        System.out.println("  a == c.intern(): " + (a == c.intern())); // true  (intern() returns the pooled one)

        // --- Immutability: methods return a NEW string, the old one never changes ---
        String s = "hello";
        s.toUpperCase();                      // result thrown away
        System.out.println("  after s.toUpperCase(): " + s);           // still "hello"
        s = s.toUpperCase();                  // now s points to the new String
        System.out.println("  after s = s.toUpperCase(): " + s);

        // --- StringBuilder (fast, not thread-safe) and StringBuffer (synchronized, thread-safe) ---
        StringBuilder sb = new StringBuilder("Java");
        sb.append(" is").append(" fun").insert(0, ">> ").reverse().reverse();
        System.out.println("  StringBuilder: " + sb + " (length " + sb.length() + ")");
        StringBuffer buffer = new StringBuffer("safe");
        buffer.append(" for threads");
        System.out.println("  StringBuffer : " + buffer);

        // Why StringBuilder? "+" in a loop creates a new String every time.
        long start = System.nanoTime();
        String slow = "";
        for (int i = 0; i < 5000; i++) slow += "x";
        long slowTime = System.nanoTime() - start;
        start = System.nanoTime();
        StringBuilder fast = new StringBuilder();
        for (int i = 0; i < 5000; i++) fast.append("x");
        long fastTime = System.nanoTime() - start;
        System.out.println("  5000 appends: String '+' = " + slowTime / 1000 + " us, StringBuilder = "
                + fastTime / 1000 + " us (lengths " + slow.length() + "/" + fast.length() + ")");

        // --- Wrapper classes: Integer, Double, Character, Boolean ---
        int primitive = 42;
        Integer boxed = primitive;            // autoboxing: int -> Integer
        int back = boxed;                     // unboxing:   Integer -> int
        System.out.println("  boxed = " + boxed + ", back = " + back);

        Integer x = 100, y = 100;             // small numbers (-128..127) come from a cache
        Integer p = 1000, q = 1000;
        System.out.println("  100 == 100   : " + (x == y));            // true
        System.out.println("  1000 == 1000 : " + (p == q));            // false! (compare with equals)
        System.out.println("  1000 equals  : " + p.equals(q));         // true

        System.out.println("  Integer.parseInt(\"123\") + 1 = " + (Integer.parseInt("123") + 1));
        System.out.println("  Double.parseDouble(\"2.5\")   = " + Double.parseDouble("2.5"));
        System.out.println("  Integer.MAX_VALUE = " + Integer.MAX_VALUE + ", Character.isDigit('7') = " + Character.isDigit('7'));
        try {
            Integer.parseInt("12abc");        // not a number
        } catch (NumberFormatException e) {   // unchecked exception
            System.out.println("  NumberFormatException: " + e.getMessage());
        }
    }
}
