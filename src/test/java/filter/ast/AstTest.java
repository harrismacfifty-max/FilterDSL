package filter.ast;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.ast.builder.AstBuilderPattern;
import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import org.junit.jupiter.api.Test;

public class AstTest {

  @Test
  void buildsStringComparison() {
    assertBuildersBuild(
        "artist == \"Beatles\"",
        new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")));
  }

  @Test
  void buildsNumberComparison() {
    assertBuildersBuild(
        "year <= 1990", new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)));
  }

  @Test
  void buildsAllComparisonOperators() {
    assertBuildersBuild(
        "year == 1965", new Expr.Comparison("year", CompOp.EQ, new Value.Num(1965)));

    assertBuildersBuild(
        "artist != \"Beatles\"",
        new Expr.Comparison("artist", CompOp.NE, new Value.Str("Beatles")));

    assertBuildersBuild("year < 1990", new Expr.Comparison("year", CompOp.LT, new Value.Num(1990)));

    assertBuildersBuild(
        "year <= 1990", new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)));

    assertBuildersBuild("year > 1990", new Expr.Comparison("year", CompOp.GT, new Value.Num(1990)));

    assertBuildersBuild(
        "year >= 1990", new Expr.Comparison("year", CompOp.GE, new Value.Num(1990)));
  }

  @Test
  void buildsInListExpression() {
    assertBuildersBuild(
        "genre in (\"rock\", \"jazz\")",
        new Expr.InList("genre", java.util.List.of(new Value.Str("rock"), new Value.Str("jazz"))));
  }

  @Test
  void buildsNotExpression() {
    assertBuildersBuild(
        "not artist == \"Beatles\"",
        new Expr.Not(new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles"))));
  }

  @Test
  void buildsAndExpression() {
    assertBuildersBuild(
        "artist == \"Beatles\" and year == 1965",
        new Expr.And(
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")),
            new Expr.Comparison("year", CompOp.EQ, new Value.Num(1965))));
  }

  @Test
  void buildsOrExpression() {
    assertBuildersBuild(
        "artist == \"Beatles\" or artist == \"Nirvana\"",
        new Expr.Or(
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")),
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Nirvana"))));
  }

  @Test
  void respectsAndPrecedenceOverOr() {
    assertBuildersBuild(
        "genre in (\"rock\", \"jazz\") or year <= 1990 and not artist == \"Beatles\"",
        new Expr.Or(
            new Expr.InList(
                "genre", java.util.List.of(new Value.Str("rock"), new Value.Str("jazz"))),
            new Expr.And(
                new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)),
                new Expr.Not(new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles"))))));
  }

  @Test
  void respectsParenthesesOverDefaultPrecedence() {
    assertBuildersBuild(
        "(year <= 1990 or artist == \"Beatles\") and year > 1960",
        new Expr.And(
            new Expr.Or(
                new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)),
                new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles"))),
            new Expr.Comparison("year", CompOp.GT, new Value.Num(1960))));
  }

  @Test
  void buildsLeftAssociativeAndChain() {
    assertBuildersBuild(
        "year > 1960 and year < 1990 and artist != \"Beatles\"",
        new Expr.And(
            new Expr.And(
                new Expr.Comparison("year", CompOp.GT, new Value.Num(1960)),
                new Expr.Comparison("year", CompOp.LT, new Value.Num(1990))),
            new Expr.Comparison("artist", CompOp.NE, new Value.Str("Beatles"))));
  }

  @Test
  void buildsLeftAssociativeOrChain() {
    assertBuildersBuild(
        "artist == \"Beatles\" or artist == \"Nirvana\" or artist == \"Queen\"",
        new Expr.Or(
            new Expr.Or(
                new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")),
                new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Nirvana"))),
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Queen"))));
  }

  private static void assertBuildersBuild(String query, Expr expected) {
    assertAll(
        () ->
            assertEquals(
                expected,
                AstBuilders.fromQuery(query, new AstBuilderPattern()::translate),
                "AstBuilderPattern result"),
        () ->
            assertEquals(
                expected,
                AstBuilders.fromQuery(query, new AstBuilderVisitor()::translate),
                "AstBuilderVisitor result"));
  }
}
