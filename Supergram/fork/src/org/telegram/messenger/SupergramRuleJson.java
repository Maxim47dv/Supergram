package org.telegram.messenger;

/** Strict JSON syntax and nesting check before Android's permissive JSONTokener. No recursion beyond 8 containers. */
final class SupergramRuleJson {
    private final String s;
    private int at;
    private SupergramRuleJson(String s) { this.s=s; }

    static void validate(String raw) throws Exception {
        SupergramRuleJson cursor = new SupergramRuleJson(raw);
        cursor.space();
        if (cursor.peek()!='{') throw invalid();
        cursor.value(0);
        cursor.space();
        if (cursor.at!=raw.length()) throw invalid();
    }
    private static Exception invalid() { return new Exception("Нужен корректный JSON-файл с правилами Supergram"); }
    private char peek() { return at<s.length()?s.charAt(at):0; }
    private void space() {
        while (at<s.length()) {
            char c=peek();
            if(c!=' ' && c!='\n' && c!='\r' && c!='\t') break;
            at++;
        }
    }
    private boolean eat(char c) {
        if (at<s.length() && s.charAt(at)==c) { at++; return true; }
        return false;
    }
    private void require(char c) throws Exception { if (!eat(c)) throw invalid(); }
    private void value(int depth) throws Exception {
        space();
        char c=peek();
        if (c=='{' || c=='[') {
            if (depth>=8) throw new Exception("Слишком сложный файл плагина");
            boolean object=c=='{';
            char end=object?'}':']';
            at++; space();
            if(eat(end)) return;
            do {
                if(object) { space(); string(); space(); require(':'); }
                value(depth+1); space();
            } while(eat(','));
            require(end);
        } else if(c=='"') string();
        else if(c=='t') literal("true");
        else if(c=='f') literal("false");
        else if(c=='n') literal("null");
        else number();
    }
    private void literal(String literal) throws Exception {
        if(!s.startsWith(literal,at)) throw invalid();
        at+=literal.length();
    }
    private void string() throws Exception {
        require('"');
        while(at<s.length()) {
            char c=s.charAt(at++);
            if(c=='"') return;
            if(c<' ') throw invalid();
            if(c=='\\') {
                if(at==s.length()) throw invalid();
                char esc=s.charAt(at++);
                if(esc=='u') {
                    for(int i=0;i<4;i++) {
                        if(at==s.length())throw invalid();
                        char h=s.charAt(at++);
                        if(!digit(h) && !(h>='a'&&h<='f') && !(h>='A'&&h<='F'))throw invalid();
                    }
                } else if("\"\\/bfnrt".indexOf(esc)<0) throw invalid();
            }
        }
        throw invalid();
    }
    private static boolean digit(char c) { return c>='0' && c<='9'; }
    private void digits() throws Exception {
        if (!digit(peek())) throw invalid();
        do { at++; } while(digit(peek()));
    }
    private void number() throws Exception {
        eat('-');
        if(!eat('0')) digits();
        if (eat('.')) digits();
        if (eat('e') || eat('E')) {
            if(!eat('+'))eat('-');
            digits();
        }
    }
}
