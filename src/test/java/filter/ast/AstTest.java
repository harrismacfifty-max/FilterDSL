package filter.ast;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.ast.builder.AstBuilderPattern;
import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import java.util.List;
import org.junit.jupiter.api.Test;

public class AstTest {

  @Test
  void buildsStringComparison() {
    assertBuilderBuilds(
        "artist == \"Beatles\"",
        new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")));
  }

  @Test
  void buildsNumberComparison() {
    assertBuilderBuilds(
        "year <= 1990", new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)));
  }

  @Test
  void simplifiesDoubleNotExpression() {
    assertBuilderBuilds(
        "not not artist == \"Beatles\"",
        new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")));
  }

  @Test
  void simplifiesDoubleNotInsideAndExpression() {
    assertBuilderBuilds(
        "year > 1960 and not not artist == \"Beatles\"",
        new Expr.And(
            new Expr.Comparison("year", CompOp.GT, new Value.Num(1960)),
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles"))));
  }

  @Test
  void simplifiesDuplicateAndExpression() {
    assertBuilderBuilds(
        "artist == \"Beatles\" and artist == \"Beatles\"",
        new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")));
  }

  @Test
  void simplifiesDuplicateOrExpression() {
    assertBuilderBuilds(
        "artist == \"Beatles\" or artist == \"Beatles\"",
        new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")));
  }

  @Test
  void buildsAllComparisonOperators() {
    assertBuilderBuilds(
        "year == 1965", new Expr.Comparison("year", CompOp.EQ, new Value.Num(1965)));

    assertBuilderBuilds(
        "artist != \"Beatles\"",
        new Expr.Comparison("artist", CompOp.NE, new Value.Str("Beatles")));

    assertBuilderBuilds("year < 1990", new Expr.Comparison("year", CompOp.LT, new Value.Num(1990)));

    assertBuilderBuilds(
        "year <= 1990", new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)));

    assertBuilderBuilds("year > 1990", new Expr.Comparison("year", CompOp.GT, new Value.Num(1990)));

    assertBuilderBuilds(
        "year >= 1990", new Expr.Comparison("year", CompOp.GE, new Value.Num(1990)));
  }

  @Test
  void buildsInListExpression() {
    assertBuilderBuilds(
        "genre in (\"rock\", \"jazz\")",
        new Expr.InList("genre", List.of(new Value.Str("rock"), new Value.Str("jazz"))));
  }

  @Test
  void buildsNotExpression() {
    assertBuilderBuilds(
        "not artist == \"Beatles\"",
        new Expr.Not(new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles"))));
  }

  @Test
  void buildsAndExpression() {
    assertBuilderBuilds(
        "artist == \"Beatles\" and year == 1965",
        new Expr.And(
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")),
            new Expr.Comparison("year", CompOp.EQ, new Value.Num(1965))));
  }

  @Test
  void buildsOrExpression() {
    assertBuilderBuilds(
        "artist == \"Beatles\" or artist == \"Nirvana\"",
        new Expr.Or(
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")),
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Nirvana"))));
  }

  @Test
  void respectsAndPrecedenceOverOr() {
    assertBuilderBuilds(
        "genre in (\"rock\", \"jazz\") or year <= 1990 and not artist == \"Beatles\"",
        new Expr.Or(
            new Expr.InList("genre", List.of(new Value.Str("rock"), new Value.Str("jazz"))),
            new Expr.And(
                new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)),
                new Expr.Not(new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles"))))));
  }

  @Test
  void respectsParenthesesOverDefaultPrecedence() {
    assertBuilderBuilds(
        "(year <= 1990 or artist == \"Beatles\") and year > 1960",
        new Expr.And(
            new Expr.Or(
                new Expr.Comparison("year", CompOp.LE, new Value.Num(1990)),
                new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles"))),
            new Expr.Comparison("year", CompOp.GT, new Value.Num(1960))));
  }

  @Test
  void buildsLeftAssociativeAndChain() {
    assertBuilderBuilds(
        "year > 1960 and year < 1990 and artist != \"Beatles\"",
        new Expr.And(
            new Expr.And(
                new Expr.Comparison("year", CompOp.GT, new Value.Num(1960)),
                new Expr.Comparison("year", CompOp.LT, new Value.Num(1990))),
            new Expr.Comparison("artist", CompOp.NE, new Value.Str("Beatles"))));
  }

  @Test
  void buildsLeftAssociativeOrChain() {
    assertBuilderBuilds(
        "artist == \"Beatles\" or artist == \"Nirvana\" or artist == \"Queen\"",
        new Expr.Or(
            new Expr.Or(
                new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")),
                new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Nirvana"))),
            new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Queen"))));
  }

  private static void assertBuilderBuilds(String query, Expr expected) {
    assertAll(
        () ->
            assertEquals(
                expected,
                AstBuilders.fromQuery(query, new AstBuilderVisitor()::translate),
                "AstBuilderVisitor result"),
        () ->
            assertEquals(
                expected,
                AstBuilders.fromQuery(query, new AstBuilderPattern()::translate),
                "AstBuilderPattern result"));
  }
}
