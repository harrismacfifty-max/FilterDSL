package filter.ast.builder;

import filter.FilterLexer;
import filter.FilterParser;
import filter.ast.nodes.Expr;
import java.util.function.Function;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;

public class AstBuilders {

  public static Expr fromQuery(String query, Function<FilterParser.QueryContext, Expr> translator) {
    return simplify(translator.apply(parse(query)));
  }

  public static Expr simplify(Expr e) {
    return switch (e) {
      case Expr.And(var left, var right) -> {
        Expr simplifiedLeft = simplify(left);
        Expr simplifiedRight = simplify(right);

        if (simplifiedLeft.equals(simplifiedRight)) {
          yield simplifiedLeft;
        }

        yield new Expr.And(simplifiedLeft, simplifiedRight);
      }

      case Expr.Or(var left, var right) -> {
        Expr simplifiedLeft = simplify(left);
        Expr simplifiedRight = simplify(right);

        if (simplifiedLeft.equals(simplifiedRight)) {
          yield simplifiedLeft;
        }

        yield new Expr.Or(simplifiedLeft, simplifiedRight);
      }

      case Expr.Not(Expr.Not(var inner)) -> simplify(inner);

      case Expr.Not(var inner) -> new Expr.Not(simplify(inner));

      case Expr.Comparison(var field, var op, var value) -> e;

      case Expr.InList(var field, var values) -> e;
    };
  }

  public static FilterParser.QueryContext parse(String query) {
    var cs = CharStreams.fromString(query);
    var lexer = new FilterLexer(cs);
    var tokens = new CommonTokenStream(lexer);
    var parser = new FilterParser(tokens);

    var ctx = parser.query();
    if (parser.getNumberOfSyntaxErrors() > 0) {
      throw new IllegalStateException("Syntax errors in query: " + query);
    }

    return ctx;
  }
}
