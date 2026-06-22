package filter.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.FilterParser;
import filter.ast.builder.AstBuilderPattern;
import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.nodes.Expr;
import filter.ast.printer.AstPrinter;
import java.util.function.Function;
import net.jqwik.api.*;

public class RoundtripPropertiesTest {

  @Property
  void visitorBuilderSupportsRoundtrip(@ForAll("simpleQueries") String query) {
    Expr firstAst = buildWithVisitor(query);
    String printed = AstPrinter.toString(firstAst);
    Expr secondAst = buildWithVisitor(printed);

    assertEquals(firstAst, secondAst);
  }

  @Property
  void patternBuilderSupportsRoundtrip(@ForAll("simpleQueries") String query) {
    Expr firstAst = buildWithPattern(query);
    String printed = AstPrinter.toString(firstAst);
    Expr secondAst = buildWithPattern(printed);

    assertEquals(firstAst, secondAst);
  }

  @Property
  void visitorAstCanBePrintedAndReadByPatternBuilder(@ForAll("simpleQueries") String query) {
    Expr visitorAst = buildWithVisitor(query);
    String printed = AstPrinter.toString(visitorAst);
    Expr patternAst = buildWithPattern(printed);

    assertEquals(visitorAst, patternAst);
  }

  @Property
  void patternAstCanBePrintedAndReadByVisitorBuilder(@ForAll("simpleQueries") String query) {
    Expr patternAst = buildWithPattern(query);
    String printed = AstPrinter.toString(patternAst);
    Expr visitorAst = buildWithVisitor(printed);

    assertEquals(patternAst, visitorAst);
  }

  @Property
  void visitorAndPatternBuilderProduceSameAst(@ForAll("simpleQueries") String query) {
    assertEquals(buildWithVisitor(query), buildWithPattern(query));
  }

  @Property
  void doubleNotIsEquivalentToInnerExpression(@ForAll("comparisons") String comparison) {
    Expr plain = buildWithPattern(comparison);
    Expr doubleNegated = buildWithPattern("not not " + comparison);

    assertEquals(plain, doubleNegated);
  }

  @Property
  void andWithSameExpressionIsSimplifiedToSingleExpression(
      @ForAll("comparisons") String comparison) {
    Expr plain = buildWithPattern(comparison);
    Expr duplicated = buildWithPattern(comparison + " and " + comparison);

    assertEquals(plain, duplicated);
  }

  @Property
  void orWithSameExpressionIsSimplifiedToSingleExpression(
      @ForAll("comparisons") String comparison) {
    Expr plain = buildWithPattern(comparison);
    Expr duplicated = buildWithPattern(comparison + " or " + comparison);

    assertEquals(plain, duplicated);
  }

  @Property
  void explicitParenthesesDoNotChangeSingleComparison(@ForAll("comparisons") String comparison) {
    Expr plain = buildWithPattern(comparison);
    Expr parenthesized = buildWithPattern("(" + comparison + ")");

    assertEquals(plain, parenthesized);
  }

  private static Expr buildWithVisitor(String query) {
    return build(query, new AstBuilderVisitor()::translate);
  }

  private static Expr buildWithPattern(String query) {
    return build(query, new AstBuilderPattern()::translate);
  }

  private static Expr build(String query, Function<FilterParser.QueryContext, Expr> translator) {
    return AstBuilders.fromQuery(query, translator);
  }

  // ---------- @Provide-Methods for Arbitraries ----------

  @Provide
  Arbitrary<String> fields() {
    return Arbitraries.of("title", "artist", "genre", "year");
  }

  @Provide
  Arbitrary<String> stringLiterals() {
    return Arbitraries.strings()
        .withChars("abcxyz")
        .ofMinLength(1)
        .ofMaxLength(5)
        .map(s -> "\"" + s + "\"");
  }

  @Provide
  Arbitrary<String> numberLiterals() {
    return Arbitraries.integers().between(1900, 2025).map(Object::toString);
  }

  @Provide
  Arbitrary<String> comparisons() {
    Arbitrary<String> ops = Arbitraries.of("==", "!=", "<", "<=", ">", ">=");

    Arbitrary<String> stringComp =
        Combinators.combine(fields(), ops, stringLiterals())
            .as((f, op, lit) -> f + " " + op + " " + lit);

    Arbitrary<String> numberComp =
        Combinators.combine(Arbitraries.of("year"), ops, numberLiterals())
            .as((f, op, lit) -> f + " " + op + " " + lit);

    return Arbitraries.oneOf(stringComp, numberComp);
  }

  @Provide
  Arbitrary<String> simpleQueries() {
    Arbitrary<String> andQuery =
        comparisons().list().ofMinSize(2).ofMaxSize(3).map(list -> String.join(" and ", list));

    Arbitrary<String> orQuery =
        comparisons().list().ofMinSize(2).ofMaxSize(3).map(list -> String.join(" or ", list));

    Arbitrary<String> notQuery = comparisons().map(comparison -> "not " + comparison);

    Arbitrary<String> parenthesizedQuery = comparisons().map(comparison -> "(" + comparison + ")");

    Arbitrary<String> mixedQuery =
        Combinators.combine(comparisons(), comparisons(), comparisons())
            .as((left, middle, right) -> left + " or " + middle + " and not " + right);

    return Arbitraries.oneOf(
        comparisons(), andQuery, orQuery, notQuery, parenthesizedQuery, mixedQuery);
  }
}
