package wo1261931780.stdataAuthorityControl.config;

import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.select.PlainSelect;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MyDataPermissionHandlerTest {

	private static final String MAPPER = DataPermissionTestMapper.class.getName();

	private final MyDataPermissionHandler handler = new MyDataPermissionHandler();

	private static PlainSelect parse(String sql) throws Exception {
		return (PlainSelect) CCJSqlParserUtil.parse(sql);
	}

	private String rewrite(String sql, String methodName) throws Exception {
		PlainSelect plainSelect = parse(sql);
		Expression expression = handler.getSqlSegment(plainSelect, MAPPER + "." + methodName);
		plainSelect.setWhere(expression);
		return plainSelect.toString();
	}

	@Test
	void selectWithoutWhere_appendsCreatorCodeCondition() throws Exception {
		String sql = rewrite("SELECT * FROM sys_user", "selectAnnotated");
		assertThat(sql).contains("sys_user.creator_code = 'demo-user'");
	}

	@Test
	void selectWithWhere_appendsAndConditionAndKeepsOriginal() throws Exception {
		String sql = rewrite("SELECT * FROM sys_user WHERE status = 0", "selectAnnotated");
		assertThat(sql)
				.contains("status = 0")
				.contains("AND")
				.contains("sys_user.creator_code = 'demo-user'");
	}

	@Test
	void selectWithAlias_usesAliasAsColumnPrefix() throws Exception {
		String sql = rewrite("SELECT u.id FROM sys_user u WHERE u.status = 0", "selectAnnotated");
		assertThat(sql)
				.contains("u.creator_code = 'demo-user'")
				.doesNotContain("sys_user.creator_code");
	}

	@Test
	void methodWithoutAnnotation_keepsOriginalWhere() throws Exception {
		String sql = rewrite("SELECT * FROM sys_user WHERE status = 0", "selectWithoutAnnotation");
		assertThat(sql)
				.contains("status = 0")
				.doesNotContain("creator_code")
				.doesNotContain("1 = 2");
	}

	@Test
	void unknownMapperClass_deniesAll() throws Exception {
		PlainSelect plainSelect = parse("SELECT * FROM sys_user WHERE status = 0");
		Expression expression = handler.getSqlSegment(plainSelect, "com.example.NotExistMapper.selectList");
		assertThat(expression.toString()).contains("1 = 2");
	}

	@Test
	void unknownMapperMethod_deniesAll() throws Exception {
		PlainSelect plainSelect = parse("SELECT * FROM sys_user WHERE status = 0");
		Expression expression = handler.getSqlSegment(plainSelect, MAPPER + ".notExistMethod");
		assertThat(expression.toString()).contains("1 = 2");
	}
}
