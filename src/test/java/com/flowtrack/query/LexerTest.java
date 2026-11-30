package com.flowtrack.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.flowtrack.api.QuerySyntaxException;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LexerTest {

    private static String tokens(String input) {
        return Lexer.tokenize(input).stream().map(Token::toString).collect(Collectors.joining(" "));
    }

    // The lexer table of the specification.
    @ParameterizedTest
    @CsvSource(delimiterString = "|", value = {
        "points!=3|IDENT(points)@0 NEQ@6 NUMBER(3)@8 EOF@9",
        "created >= -7d|IDENT(created)@0 GTE@8 DURATION(-7d)@11 EOF@14",
        "key ~ FT-12|IDENT(key)@0 TILDE@4 IDENT(FT-12)@6 EOF@11",
        "a<b<=c>d>=e|IDENT(a)@0 LT@1 IDENT(b)@2 LTE@3 IDENT(c)@5 GT@6 IDENT(d)@7 GTE@8 IDENT(e)@10 EOF@11",
        "label IN (ui, api)|IDENT(label)@0 IN@6 LPAREN@9 IDENT(ui)@10 COMMA@12 IDENT(api)@14 RPAREN@17 EOF@18"
    })
    void tokensWithTheirPositions(String input, String expected) {
        assertEquals(expected, tokens(input));
    }

    @Test
    void keywordsIgnoreCaseAndKeepTheirText() {
        List<Token> t = Lexer.tokenize("not And oR order BY desc asc is Empty in");
        assertEquals(List.of(TokenType.NOT, TokenType.AND, TokenType.OR, TokenType.ORDER, TokenType.BY, TokenType.DESC,
                TokenType.ASC, TokenType.IS, TokenType.EMPTY, TokenType.IN, TokenType.EOF),
                t.stream().map(Token::type).toList());
        assertEquals("And", t.get(1).text());
    }

    @Test
    void stringContentAndEscapes() {
        List<Token> t = Lexer.tokenize("text ~ \"say \\\"hi\\\" C:\\\\temp\"");
        assertEquals(TokenType.STRING, t.get(2).type());
        assertEquals("say \"hi\" C:\\temp", t.get(2).text());
        assertEquals(7, t.get(2).position());
    }

    @Test
    void emptyInputGivesOnlyEof() {
        assertEquals("EOF@0", tokens(""));
        assertEquals("EOF@3", tokens("   "));
        assertEquals("EOF@0", tokens(null));
    }

    @Test
    void identsMayContainUnderscoresDotsAndDashes() {
        assertEquals("IDENT(story_points)@0 IDENT(v1.2)@13 IDENT(_x)@18 EOF@20", tokens("story_points v1.2 _x"));
    }

    private static void assertError(String input, String message, int position) {
        QuerySyntaxException e = assertThrows(QuerySyntaxException.class, () -> Lexer.tokenize(input));
        assertEquals(message, e.error().message());
        assertEquals(position, e.error().position());
    }

    @Test
    void unterminatedStringPointsAtTheOpeningQuote() {
        assertError("title = \"abc", "Unterminated string", 8);
    }

    @Test
    void unexpectedCharacters() {
        assertError("status = @", "Unexpected character '@'", 9);
        assertError("a ! b", "Unexpected character '!'", 2);
        assertError("x = - 3", "Unexpected character '-'", 4);
    }

    @Test
    void badDurations() {
        assertError("created > -7", "Invalid duration (use -7d)", 10);
        assertError("created > -7days", "Invalid duration (use -7d)", 10);
    }
}
