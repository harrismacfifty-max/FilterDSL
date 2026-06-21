package filter.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.nodes.CompOp;
import filter.ast.nodes.Expr;
import filter.ast.nodes.Value;
import org.junit.jupiter.api.Test;

class AstBuilderVisitorTest {

  @Test
  void buildsComparisonWithVisitor() {
    Expr actual = AstBuilders.fromQuery("artist == \"Beatles\"", new AstBuilderVisitor()::translate);

    assertEquals(
        new Expr.Comparison("artist", CompOp.EQ, new Value.Str("Beatles")),
        actual);
  }
}