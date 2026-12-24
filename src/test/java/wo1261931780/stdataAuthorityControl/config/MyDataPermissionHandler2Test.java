package wo1261931780.stdataAuthorityControl.config;

import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.select.PlainSelect;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class MyDataPermissionHandler2Test {

	private static final String MAPPER = DataPermissionTestMapper.class.getName();

	private static PlainSelect parse(String sql) throws Exception {
		return (PlainSelect) CCJSqlParserUtil.parse(sql);
	}

	private static String rewrite(MyDataPermissionHandler2 handler, String sql, String methodName) throws Exception {
		PlainSelect plainSelect = parse(sql);
		Expression expression = handler.getSqlSegment(plainSelect, MAPPER + "." + methodName);
		plainSelect.setWhere(expression);
		return plainSelect.toString();
	}

	@Test
	void defaultRole_myself_appendsEqualsCondition() throws Exception {
		String sql = rewrite(new MyDataPermissionHandler2(), "SELECT * FROM sys_user WHERE status = 0", "selectAnnotated");
		assertThat(sql)
				.contains("status = 0")
				.contains("sys_user.creator_code = 'demo-user'");
	}

	@Test
	void roleDataManager_all_keepsOriginalWhere() throws Exception {
		MyDataPermissionHandler2 handler = new MyDataPermissionHandler2()
				.setRoleCodeSupplier(() -> Set.of(DataPermission.DATA_MANAGER.getCode()));
		String sql = rewrite(handler, "SELECT * FROM sys_user WHERE status = 0", "selectAnnotated");
		assertThat(sql)
				.contains("status = 0")
				.doesNotContain("creator_code");
	}

	@Test
	void roleDataAuditor_dept_appendsInConditionWithExpressionList() throws Exception {
		MyDataPermissionHandler2 handler = new MyDataPermissionHandler2()
				.setRoleCodeSupplier(() -> Set.of(DataPermission.DATA_AUDITOR.getCode()))
				.setDeptUserCodeSupplier(() -> List.of("dept-user-1", "dept-user-2"));
		String sql = rewrite(handler, "SELECT * FROM sys_user WHERE status = 0", "selectAnnotated");
		assertThat(sql)
				.contains("status = 0")
				.contains("sys_user.creator_code IN ('dept-user-1', 'dept-user-2')");
	}

	@Test
	void customUserCode_myself_usesInjectedUser() throws Exception {
		MyDataPermissionHandler2 handler = new MyDataPermissionHandler2()
				.setUserCodeSupplier(() -> "alice");
		String sql = rewrite(handler, "SELECT * FROM sys_user u WHERE u.status = 0", "selectAnnotated");
		assertThat(sql).contains("u.creator_code = 'alice'");
	}

	@Test
	void methodWithoutAnnotation_keepsOriginalWhere() throws Exception {
		String sql = rewrite(new MyDataPermissionHandler2(), "SELECT * FROM sys_user WHERE status = 0", "selectWithoutAnnotation");
		assertThat(sql)
				.contains("status = 0")
				.doesNotContain("creator_code");
	}
}
