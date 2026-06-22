package filter.ast.builder;

import filter.FilterParser;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;

public class AstBuilderPattern {

  // Public entry point
  // query  : expr EOF
  public Expr translate(FilterParser.QueryContext ctx) {
    return buildExpr(ctx.expr());
  }

  // expr: orExpr
  private Expr buildExpr(FilterParser.ExprContext ctx) {
    return buildOrExpr(ctx.orExpr());
  }

  // orExpr : andExpr (OR andExpr)*
  private Expr buildOrExpr(FilterParser.OrExprContext ctx) {
    List<FilterParser.AndExprContext> parts = ctx.andExpr();

    Expr result = buildAndExpr(parts.get(0));

    for (int i = 1; i < parts.size(); i++) {
      result = new Expr.Or(result, buildAndExpr(parts.get(i)));
    }

    return result;
  }

  // andExpr: notExpr (AND notExpr)*
  private Expr buildAndExpr(FilterParser.AndExprContext ctx) {
    List<FilterParser.NotExprContext> parts = ctx.notExpr();

    Expr result = buildNotExpr(parts.get(0));

    for (int i = 1; i < parts.size(); i++) {
      result = new Expr.And(result, buildNotExpr(parts.get(i)));
    }

    return result;
  }

  // notExpr: NOT notExpr | primary
  private Expr buildNotExpr(FilterParser.NotExprContext ctx) {
    ParseTree firstChild = ctx.getChild(0);

    return switch (firstChild) {
      case TerminalNode token when token.getSymbol().getType() == FilterParser.NOT ->
          new Expr.Not(buildNotExpr(ctx.notExpr()));
      case FilterParser.PrimaryContext primary -> buildPrimary(primary);
      default ->
          throw new IllegalStateException(
              "Unexpected not-expression child: " + firstChild.getText());
    };
  }

  // primary: comparison | '(' expr ')'
  private Expr buildPrimary(FilterParser.PrimaryContext ctx) {
    ParseTree firstChild = ctx.getChild(0);

    return switch (firstChild) {
      case FilterParser.ComparisonContext comparison -> buildComparison(comparison);
      case TerminalNode ignored -> buildExpr(ctx.expr());
      default ->
          throw new IllegalStateException("Unexpected primary child: " + firstChild.getText());
    };
  }

  // comparison
  //   : IDENTIFIER op=COMPOP value=literal
  //   | IDENTIFIER IN '(' literalList ')'
  private Expr buildComparison(FilterParser.ComparisonContext ctx) {
    String field = ctx.IDENTIFIER().getText();
    ParseTree operator = ctx.getChild(1);

    return switch (operator) {
      case TerminalNode token when token.getSymbol().getType() == FilterParser.COMPOP ->
          new Expr.Comparison(
              field, CompOp.fromSymbol(token.getText()), buildLiteral(ctx.literal()));
      case TerminalNode token when token.getSymbol().getType() == FilterParser.IN ->
          new Expr.InList(field, buildLiteralList(ctx.literalList()));
      default ->
          throw new IllegalStateException("Unexpected comparison operator: " + operator.getText());
    };
  }

  // literalList: literal (',' literal)*
  private List<Value> buildLiteralList(FilterParser.LiteralListContext ctx) {
    List<Value> values = new ArrayList<>();

    for (FilterParser.LiteralContext literal : ctx.literal()) {
      values.add(buildLiteral(literal));
    }

    return values;
  }

  // literal: STRING | NUMBER
  private Value buildLiteral(FilterParser.LiteralContext ctx) {
    ParseTree child = ctx.getChild(0);

    return switch (child) {
      case TerminalNode token ->
          switch (token.getSymbol().getType()) {
            case FilterParser.STRING -> new Value.Str(unquote(token.getText()));
            case FilterParser.NUMBER -> new Value.Num(Integer.parseInt(token.getText()));
            default -> throw new IllegalStateException("Unexpected literal: " + token.getText());
          };
      default -> throw new IllegalStateException("Unexpected literal child: " + child.getText());
    };
  }

  private String unquote(String text) {
    String inner = text.substring(1, text.length() - 1);
    StringBuilder result = new StringBuilder();

    boolean escaped = false;

    for (int i = 0; i < inner.length(); i++) {
      char current = inner.charAt(i);

      if (escaped) {
        result.append(current);
        escaped = false;
      } else if (current == '\\') {
        escaped = true;
      } else {
        result.append(current);
      }
    }

    if (escaped) {
      result.append('\\');
    }

    return result.toString();
  }
}
