package filter.ast;

import static org.junit.jupiter.api.Assertions.assertEquals;

import filter.FilterParser;
import filter.ast.builder.AstBuilderPattern;
import filter.ast.builder.AstBuilderVisitor;
import filter.ast.builder.AstBuilders;
import filter.ast.nodes.Expr;
import filter.ast.printer.AstPrinter;
import java.util.List;
import java.util.function.Function;
import org.approvaltests.Approvals;
import org.junit.jupiter.api.Test;

public class ApprovalTest {

  private static final List<String> REPRESENTATIVE_QUERIES =
      List.of(
          "artist == \"Beatles\"",
          "year == 1965",
          "artist == \"Beatles\" and year == 1965",
          "artist == \"Beatles\" or artist == \"Nirvana\"",
          "not artist == \"Beatles\"",
          "not not artist == \"Beatles\"",
          "genre in (\"rock\", \"jazz\")",
          "genre in (\"rock\", \"jazz\") or year <= 1990 and not artist == \"Beatles\"",
          "(year <= 1990 or artist == \"Beatles\") and year > 1960",
          "year > 1960 and year < 1990 and artist != \"Beatles\"",
          "artist == \"Beatles\" or artist == \"Nirvana\" or artist == \"Queen\"",
          "artist == \"Beatles\" and artist == \"Beatles\"");

  @Test
  void approvesRepresentativeAstBuilderOutputs() {
    StringBuilder report = new StringBuilder();

    for (String query : REPRESENTATIVE_QUERIES) {
      Expr visitorAst = buildWithVisitor(query);
      Expr patternAst = buildWithPattern(query);

      String visitorOutput = AstPrinter.toString(visitorAst);
      String patternOutput = AstPrinter.toString(patternAst);

      assertEquals(visitorOutput, patternOutput, "Builder outputs differ for query: " + query);

      report.append("Query:\n");
      report.append(query).append("\n\n");

      report.append("Visitor:\n");
      report.append(visitorOutput).append("\n\n");

      report.append("Pattern:\n");
      report.append(patternOutput).append("\n\n");

      report.append("-".repeat(80)).append("\n\n");
    }

    Approvals.verify(report.toString());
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
}
