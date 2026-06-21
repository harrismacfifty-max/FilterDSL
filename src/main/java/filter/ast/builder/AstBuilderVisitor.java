package filter.ast.builder;

import filter.FilterBaseVisitor;
import filter.FilterParser;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class AstBuilderVisitor extends FilterBaseVisitor<Void> {

  private final Deque<Expr> exprStack = new ArrayDeque<>();
  private final Deque<Value> valueStack = new ArrayDeque<>();
  private final Deque<List<Value>> valueListStack = new ArrayDeque<>();

  // Public entry point
  public Expr translate(FilterParser.QueryContext ctx) {
    exprStack.clear();
    valueStack.clear();
    valueListStack.clear();

    visit(ctx);

    if (exprStack.size() != 1) {
      throw new IllegalStateException("Expected exactly one expression on the stack");
    }

    return exprStack.pop();
  }

  // query  : expr EOF
  @Override
  public Void visitQuery(FilterParser.QueryContext ctx) {
    visit(ctx.expr());
    return null;
  }

  // expr: orExpr
  @Override
  public Void visitExpr(FilterParser.ExprContext ctx) {
    visit(ctx.orExpr());
    return null;
  }

  // orExpr : andExpr (OR andExpr)*
  @Override
  public Void visitOrExpr(FilterParser.OrExprContext ctx) {
    int stackSizeBefore = exprStack.size();

    for (FilterParser.AndExprContext andExpr : ctx.andExpr()) {
      visit(andExpr);
    }

    List<Expr> operands = popExpressionsInOriginalOrder(exprStack.size() - stackSizeBefore);
    exprStack.push(foldOr(operands));

    return null;
  }

  // andExpr: notExpr (AND notExpr)*
  @Override
  public Void visitAndExpr(FilterParser.AndExprContext ctx) {
    int stackSizeBefore = exprStack.size();

    for (FilterParser.NotExprContext notExpr : ctx.notExpr()) {
      visit(notExpr);
    }

    List<Expr> operands = popExpressionsInOriginalOrder(exprStack.size() - stackSizeBefore);
    exprStack.push(foldAnd(operands));

    return null;
  }

  // notExpr: NOT notExpr | primary
  @Override
  public Void visitNotExpr(FilterParser.NotExprContext ctx) {
    if (ctx.NOT() != null) {
      visit(ctx.notExpr());
      exprStack.push(new Expr.Not(exprStack.pop()));
    } else {
      visit(ctx.primary());
    }

    return null;
  }

  // primary: comparison | '(' expr ')'
  @Override
  public Void visitPrimary(FilterParser.PrimaryContext ctx) {
    if (ctx.comparison() != null) {
      visit(ctx.comparison());
    } else {
      visit(ctx.expr());
    }

    return null;
  }

  // comparison
  //   : IDENTIFIER op=COMPOP value=literal
  //   | IDENTIFIER IN '(' literalList ')'
  @Override
  public Void visitComparison(FilterParser.ComparisonContext ctx) {
    String field = ctx.IDENTIFIER().getText();

    if (ctx.COMPOP() != null) {
      visit(ctx.literal());

      Value value = valueStack.pop();
      CompOp op = CompOp.fromSymbol(ctx.COMPOP().getText());

      exprStack.push(new Expr.Comparison(field, op, value));
    } else {
      visit(ctx.literalList());

      List<Value> values = valueListStack.pop();

      exprStack.push(new Expr.InList(field, values));
    }

    return null;
  }

  // literalList: literal (',' literal)*
  @Override
  public Void visitLiteralList(FilterParser.LiteralListContext ctx) {
    int stackSizeBefore = valueStack.size();

    for (FilterParser.LiteralContext literal : ctx.literal()) {
      visit(literal);
    }

    valueListStack.push(popValuesInOriginalOrder(valueStack.size() - stackSizeBefore));

    return null;
  }

  // literal: STRING | NUMBER
  @Override
  public Void visitLiteral(FilterParser.LiteralContext ctx) {
    if (ctx.STRING() != null) {
      valueStack.push(new Value.Str(unquote(ctx.STRING().getText())));
    } else {
      valueStack.push(new Value.Num(Integer.parseInt(ctx.NUMBER().getText())));
    }

    return null;
  }

  private List<Expr> popExpressionsInOriginalOrder(int count) {
    List<Expr> expressions = new ArrayList<>();

    for (int i = 0; i < count; i++) {
      expressions.add(0, exprStack.pop());
    }

    return expressions;
  }

  private List<Value> popValuesInOriginalOrder(int count) {
    List<Value> values = new ArrayList<>();

    for (int i = 0; i < count; i++) {
      values.add(0, valueStack.pop());
    }

    return values;
  }

  private Expr foldAnd(List<Expr> operands) {
    if (operands.isEmpty()) {
      throw new IllegalStateException("Expected at least one operand for and-expression");
    }

    Expr result = operands.get(0);

    for (int i = 1; i < operands.size(); i++) {
      result = new Expr.And(result, operands.get(i));
    }

    return result;
  }

  private Expr foldOr(List<Expr> operands) {
    if (operands.isEmpty()) {
      throw new IllegalStateException("Expected at least one operand for or-expression");
    }

    Expr result = operands.get(0);

    for (int i = 1; i < operands.size(); i++) {
      result = new Expr.Or(result, operands.get(i));
    }

    return result;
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
