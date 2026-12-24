package wo1261931780.stdataAuthorityControl.config;

import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.HexValue;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.expression.operators.relational.InExpression;
import net.sf.jsqlparser.expression.operators.relational.ParenthesedExpressionList;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.select.PlainSelect;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Created by Intellij IDEA.
 * Project:st-dataAuthorityControl
 * Package:wo1261931780.stdataAuthorityControl.config
 *
 * @author liujiajun_junw
 * @Date 2024-05-22-36  星期五
 * @Description 进阶版数据权限处理器：按角色数据范围（ALL / DEPT / MYSELF）拼接 SQL 条件。
 * 演示项目不依赖安全框架与远程服务，用户编码、角色编码、部门用户列表通过 Supplier 注入，默认使用 demo 数据。
 * JSqlParser 5.x 已移除 ItemsList，IN 条件改用 ExpressionList。
 */
@Slf4j
public class MyDataPermissionHandler2 {

	private Supplier<String> userCodeSupplier = () -> MyDataPermissionHandler.DEMO_USER_CODE;

	private Supplier<Set<String>> roleCodeSupplier = () -> Set.of(DataPermission.DATA_OPERATOR.getCode());

	private Supplier<Collection<String>> deptUserCodeSupplier = () -> List.of(MyDataPermissionHandler.DEMO_USER_CODE);

	public MyDataPermissionHandler2 setUserCodeSupplier(Supplier<String> userCodeSupplier) {
		this.userCodeSupplier = Objects.requireNonNull(userCodeSupplier);
		return this;
	}

	public MyDataPermissionHandler2 setRoleCodeSupplier(Supplier<Set<String>> roleCodeSupplier) {
		this.roleCodeSupplier = Objects.requireNonNull(roleCodeSupplier);
		return this;
	}

	public MyDataPermissionHandler2 setDeptUserCodeSupplier(Supplier<Collection<String>> deptUserCodeSupplier) {
		this.deptUserCodeSupplier = Objects.requireNonNull(deptUserCodeSupplier);
		return this;
	}

	/**
	 * 获取数据权限 SQL 片段
	 *
	 * @param plainSelect  查询对象
	 * @param whereSegment 查询条件片段（MappedStatement id，格式：Mapper 全限定名.方法名）
	 * @return JSqlParser 条件表达式
	 */
	public Expression getSqlSegment(PlainSelect plainSelect, String whereSegment) {
		// 待执行 SQL Where 条件表达式
		Expression where = plainSelect.getWhere();
		if (where == null) {
			where = new HexValue(" 1 = 1 ");
		}
		log.info("开始进行权限过滤,where: {},mappedStatementId: {}", where, whereSegment);
		int lastDot = whereSegment == null ? -1 : whereSegment.lastIndexOf(".");
		if (lastDot <= 0 || lastDot == whereSegment.length() - 1) {
			return new HexValue(" 1 = 2 ");
		}
		// 获取 mapper 名称
		String className = whereSegment.substring(0, lastDot);
		// 获取方法名
		String methodName = whereSegment.substring(lastDot + 1);
		if (!(plainSelect.getFromItem() instanceof Table fromItem)) {
			// 子查询等复杂 FROM 无法确定主表，按无权查看处理
			return new HexValue(" 1 = 2 ");
		}
		// 有别名用别名，无别名用表名，防止字段冲突报错
		Alias fromItemAlias = fromItem.getAlias();
		String mainTableName = fromItemAlias == null ? fromItem.getName() : fromItemAlias.getName();
		try {
			boolean methodFound = false;
			// 遍历判断 mapper 的所有方法，判断方法上是否有 @UserDataPermission
			for (Method m : Class.forName(className).getMethods()) {
				if (!Objects.equals(m.getName(), methodName)) {
					continue;
				}
				methodFound = true;
				if (m.getAnnotation(UserDataPermission.class) == null) {
					continue;
				}
				// 1、当前用户Code
				String userCode = userCodeSupplier.get();
				// 2、当前角色即角色或角色类型（可能多种角色）
				Set<String> roleCodeSet = roleCodeSupplier.get();
				DataScope scopeType = DataPermission.getScope(roleCodeSet);
				switch (scopeType) {
					// 查看全部
					case ALL:
						return where;
					// 查看本部门用户数据
					case DEPT:
						// 创建 IN 表达式：JSqlParser 5.x 移除了 ItemsList，带括号的列表用 ParenthesedExpressionList
						List<StringValue> deptValues = deptUserCodeSupplier.get().stream()
								.map(StringValue::new)
								.collect(Collectors.toList());
						ParenthesedExpressionList<StringValue> deptList = new ParenthesedExpressionList<>(deptValues);
						InExpression inExpressionDept = new InExpression(new Column(mainTableName + ".creator_code"), deptList);
						return new AndExpression(where, inExpressionDept);
					// 查看自己的数据
					case MYSELF:
						//  = 表达式
						EqualsTo usesEqualsTo = new EqualsTo();
						usesEqualsTo.setLeftExpression(new Column(mainTableName + ".creator_code"));
						usesEqualsTo.setRightExpression(new StringValue(userCode));
						return new AndExpression(where, usesEqualsTo);
					default:
						break;
				}
			}
			if (methodFound) {
				// 方法存在但没有 @UserDataPermission 注解，不追加权限条件
				return where;
			}
		} catch (ClassNotFoundException e) {
			log.warn("未找到 Mapper 类，按无权查看处理: {}", className, e);
		}
		// 说明无权查看
		return new HexValue(" 1 = 2 ");
	}
}
