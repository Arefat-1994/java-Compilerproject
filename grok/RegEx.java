// RegEx.java
import java.util.regex.Pattern;
import java.util.regex.Matcher;

public class RegEx {
    private String regex;

    public RegEx(String expr) {
        this.regex = expr;
    }

    public boolean matches(String input) {
        Pattern p = Pattern.compile(regex);
        Matcher m = p.matcher(input);
        return m.matches();
    }

    // Placeholder for regex to NFA conversion using Thompson's
    // Full impl would build NFA from regex tree
    public NFA toNFA() {
        NFA nfa = new NFA();
        // Simplified: assume simple regex like (a|b)*
        // Full Thompson's construction needed for general
        nfa.addState("q0");
        nfa.setStart("q0");
        nfa.addFinal("q0"); // For *
        return nfa;
    }

    public String getRegex() { return regex; }
}