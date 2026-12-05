import com.hufung.mathkeyboard.Grammar;

public class GrammarTest {
    static int pass = 0, fail = 0;
    static void check(String input, String expected) {
        Grammar.Result r = Grammar.check(input);
        if (r.corrected.equals(expected)) {
            pass++;
            System.out.println("PASS " + input + " -> " + r.corrected);
        } else {
            fail++;
            System.out.println("FAIL " + input + " -> got <" + r.corrected + "> want <" + expected + ">");
        }
        for (Grammar.Issue i : r.issues) {
            System.out.println("     fix: " + i.label + " [" + i.before + "] -> [" + i.after + "]");
        }
    }
    public static void main(String[] args) {
        check("i recieve teh adress", "I receive the address");
        check("he are happy", "He is happy");
        check("this  is   a test", "This is a test");
        check("a apple", "An apple");
        check("an book", "a book");
        check("hello , world", "Hello, world");
        check("x = teh square root of x", "x = the square root of x");
        check("i is solving teh equation", "I am solving the equation");
        check("we has a result , but teh wich is wrong", "We have a result, but the which is wrong");
        check("x = teh square root of x plus 1", "x = the square root of x plus 1");
        check("already correct sentence.", "Already correct sentence.");
        System.out.println("TOTAL " + pass + " pass / " + fail + " fail");
        if (fail > 0) System.exit(1);
    }
}
