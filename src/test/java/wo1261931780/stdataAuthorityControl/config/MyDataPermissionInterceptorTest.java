package wo1261931780.stdataAuthorityControl.config;

import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MyDataPermissionInterceptorTest {

	private static final String MAPPER = DataPermissionTestMapper.class.getName();

	private MyDataPermissionInterceptor interceptor;

	@BeforeEach
	void setUp() {
		interceptor = new MyDataPermissionInterceptor(new MyDataPermissionHandler());
	}

	@Test
	void parserSingle_select_appendsPermissionCondition() {
		String sql = interceptor.parserSingle("SELECT * FROM sys_user WHERE status = 0", MAPPER + ".selectAnnotated");
		assertThat(sql)
				.contains("status = 0")
				.contains("sys_user.creator_code = 'demo-user'");
	}

	@Test
	void parserSingle_union_appendsPermissionConditionToEachSelect() {
		String sql = interceptor.parserSingle(
				"SELECT id FROM sys_user WHERE status = 0 UNION ALL SELECT id FROM sys_user WHERE status = 1",
				MAPPER + ".selectAnnotated");
		assertThat(sql.split("creator_code = 'demo-user'", -1).length - 1).isEqualTo(2);
	}

	@Test
	void parserSingle_selectWithoutAnnotation_isNotModified() {
		String sql = interceptor.parserSingle("SELECT * FROM sys_user WHERE status = 0", MAPPER + ".selectWithoutAnnotation");
		assertThat(sql)
				.contains("status = 0")
				.doesNotContain("creator_code");
	}

	@Test
	void parserSingle_update_isNotModified() {
		String sql = interceptor.parserSingle("UPDATE sys_user SET status = 1 WHERE id = 1", MAPPER + ".selectAnnotated");
		assertThat(sql)
				.contains("UPDATE sys_user")
				.doesNotContain("creator_code");
	}

	@Test
	void parserSingle_delete_isNotModified() {
		String sql = interceptor.parserSingle("DELETE FROM sys_user WHERE id = 1", MAPPER + ".selectAnnotated");
		assertThat(sql)
				.contains("DELETE FROM sys_user")
				.doesNotContain("creator_code");
	}

	@Test
	void beforeQuery_select_rewritesBoundSql() throws Exception {
		MappedStatement ms = mock(MappedStatement.class);
		when(ms.getId()).thenReturn(MAPPER + ".selectAnnotated");
		BoundSql boundSql = new BoundSql(new Configuration(), "SELECT * FROM sys_user WHERE status = 0", List.of(), null);
		interceptor.beforeQuery(null, ms, null, null, null, boundSql);
		assertThat(boundSql.getSql())
				.contains("status = 0")
				.contains("sys_user.creator_code = 'demo-user'");
	}

	@Test
	void beforeQuery_update_keepsBoundSqlWithoutPermissionCondition() throws Exception {
		MappedStatement ms = mock(MappedStatement.class);
		when(ms.getId()).thenReturn(MAPPER + ".selectAnnotated");
		BoundSql boundSql = new BoundSql(new Configuration(), "UPDATE sys_user SET status = 1 WHERE id = 1", List.of(), null);
		interceptor.beforeQuery(null, ms, null, null, null, boundSql);
		assertThat(boundSql.getSql())
				.contains("UPDATE sys_user")
				.doesNotContain("creator_code");
	}
}
