package com.flowtrack.query;

import com.flowtrack.api.QuerySyntaxException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/*
 * First step of the query compiler: cuts the text into tokens and remembers where each one starts.
 * Hand-written (no regex library) so every error has an exact position.
 */
public final class Lexer {

    private static final Map<String, TokenType> KEYWORDS = Map.of(
            "AND", TokenType.AND, "OR", TokenType.OR, "NOT", TokenType.NOT, "IN", TokenType.IN,
            "IS", TokenType.IS, "EMPTY", TokenType.EMPTY, "ORDER", TokenType.ORDER, "BY", TokenType.BY,
            "ASC", TokenType.ASC, "DESC", TokenType.DESC);

    private final String input;
    private final List<Token> tokens = new ArrayList<>();
    private int pos;

    public Lexer(String input) {
        this.input = input == null ? "" : input;
    }

    public static List<Token> tokenize(String input) {
        return new Lexer(input).tokenize();
    }

    public List<Token> tokenize() {
        tokens.clear();
        pos = 0;
        while (pos < input.length()) {
            char ch = input.charAt(pos);
            if (Character.isWhitespace(ch)) {
                pos++;
            } else if (ch == '(') {
                single(TokenType.LPAREN);
            } else if (ch == ')') {
                single(TokenType.RPAREN);
            } else if (ch == ',') {
                single(TokenType.COMMA);
            } else if (ch == '~') {
                single(TokenType.TILDE);
            } else if (ch == '=') {
                single(TokenType.EQ);
            } else if (ch == '!' || ch == '<' || ch == '>') {
                comparison(ch);
            } else if (ch == '"') {
                string();
            } else if (Character.isDigit(ch)) {
                number();
            } else if (ch == '-') {
                duration();
            } else if (Character.isLetter(ch) || ch == '_') {
                identOrKeyword();
            } else {
                throw new QuerySyntaxException("Unexpected character '" + ch + "'", pos);
            }
        }
        tokens.add(new Token(TokenType.EOF, "", input.length()));
        return List.copyOf(tokens);
    }

    private void single(TokenType type) {
        tokens.add(new Token(type, String.valueOf(input.charAt(pos)), pos));
        pos++;
    }

    // != < <= > >=   (a '!' alone is an error)
    private void comparison(char first) {
        boolean withEquals = pos + 1 < input.length() && input.charAt(pos + 1) == '=';
        TokenType type;
        if (first == '!') {
            if (!withEquals) {
                throw new QuerySyntaxException("Unexpected character '!'", pos);
            }
            type = TokenType.NEQ;
        } else if (first == '<') {
            type = withEquals ? TokenType.LTE : TokenType.LT;
        } else {
            type = withEquals ? TokenType.GTE : TokenType.GT;
        }
        int length = withEquals ? 2 : 1;
        tokens.add(new Token(type, input.substring(pos, pos + length), pos));
        pos += length;
    }

    // "..." with \" and \\ as escapes. The token text is the content without the quotes.
    private void string() {
        int start = pos;
        pos++;
        StringBuilder sb = new StringBuilder();
        while (pos < input.length()) {
            char ch = input.charAt(pos);
            if (ch == '"') {
                pos++;
                tokens.add(new Token(TokenType.STRING, sb.toString(), start));
                return;
            }
            if (ch == '\\' && pos + 1 < input.length()
                    && (input.charAt(pos + 1) == '"' || input.charAt(pos + 1) == '\\')) {
                sb.append(input.charAt(pos + 1));
                pos += 2;
            } else {
                sb.append(ch);
                pos++;
            }
        }
        throw new QuerySyntaxException("Unterminated string", start);
    }

    private void number() {
        int start = pos;
        while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
            pos++;
        }
        tokens.add(new Token(TokenType.NUMBER, input.substring(start, pos), start));
    }

    // -7d means "7 days ago"
    private void duration() {
        int start = pos;
        int p = pos + 1;
        if (p >= input.length() || !Character.isDigit(input.charAt(p))) {
            throw new QuerySyntaxException("Unexpected character '-'", start);
        }
        while (p < input.length() && Character.isDigit(input.charAt(p))) {
            p++;
        }
        if (p >= input.length() || input.charAt(p) != 'd' || (p + 1 < input.length() && isIdentPart(input.charAt(p + 1)))) {
            throw new QuerySyntaxException("Invalid duration (use -7d)", start);
        }
        pos = p + 1;
        tokens.add(new Token(TokenType.DURATION, input.substring(start, pos), start));
    }

    // A letter or '_', then letters, digits, '_', '-' or '.', so FT-12 is one token.
    private void identOrKeyword() {
        int start = pos;
        while (pos < input.length() && isIdentPart(input.charAt(pos))) {
            pos++;
        }
        String text = input.substring(start, pos);
        TokenType keyword = KEYWORDS.get(text.toUpperCase(Locale.ROOT));
        tokens.add(new Token(keyword != null ? keyword : TokenType.IDENT, text, start));
    }

    private static boolean isIdentPart(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_' || ch == '-' || ch == '.';
    }
}
