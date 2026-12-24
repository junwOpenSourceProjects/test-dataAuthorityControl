package wo1261931780.stdataAuthorityControl.config;

import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.expression.Alias;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.HexValue;
import net.sf.jsqlparser.expression.StringValue;
import net.sf.jsqlparser.expression.operators.conditional.AndExpression;
import net.sf.jsqlparser.expression.operators.relational.EqualsTo;
import net.sf.jsqlparser.schema.Column;
import net.sf.jsqlparser.schema.Table;
import net.sf.jsqlparser.statement.select.PlainSelect;

import java.lang.reflect.Method;
import java.util.Objects;

/**
 * Created by Intellij IDEA.
 * Project:st-dataAuthorityControl
 * Package:wo1261931780.stdataAuthorityControl.config
 *
 * @author liujiajun_junw
 * @Date 2024-05-22-19  星期五
 * @Description 拦截器处理器，基础只涉及 = 表达式，要查询集合范围 in 看进阶版用例
 */
@Slf4j
public class MyDataPermissionHandler {

	/** 演示用当前登录用户编码；接入安全框架后改为从登录上下文获取 */
	public static final String DEMO_USER_CODE = "demo-user";

	/** 无权限时使用的条件 */
	private static final String DENY_CONDITION = " 1 = 2 ";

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
			// 无法解析出 Mapper 方法，按无权查看处理
			return new HexValue(DENY_CONDITION);
		}
		// 获取 mapper 名称
		String className = whereSegment.substring(0, lastDot);
		// 获取方法名
		String methodName = whereSegment.substring(lastDot + 1);
		if (!(plainSelect.getFromItem() instanceof Table fromItem)) {
			// 子查询等复杂 FROM 无法确定主表，按无权查看处理
			return new HexValue(DENY_CONDITION);
		}
		// 有别名用别名，无别名用表名，防止字段冲突报错
		Alias fromItemAlias = fromItem.getAlias();
		String mainTableName = fromItemAlias == null ? fromItem.getName() : fromItemAlias.getName();
		try {
			Class<?> mapperClass = Class.forName(className);
			boolean methodFound = false;
			// 遍历判断 mapper 的所有方法，判断方法上是否有 @UserDataPermission
			for (Method m : mapperClass.getMethods()) {
				if (!Objects.equals(m.getName(), methodName)) {
					continue;
				}
				methodFound = true;
				UserDataPermission annotation = m.getAnnotation(UserDataPermission.class);
				if (annotation == null) {
					continue;
				}
				// 1、当前用户Code（演示代码，注释掉需要安全框架的实现）
				// User user = SecurityUtils.getUser();
				// 查看自己的数据
				//  = 表达式
				EqualsTo usesEqualsTo = new EqualsTo();
				usesEqualsTo.setLeftExpression(new Column(mainTableName + ".creator_code"));
				usesEqualsTo.setRightExpression(new StringValue(DEMO_USER_CODE));
				return new AndExpression(where, usesEqualsTo);
			}
			if (methodFound) {
				// 方法存在但没有 @UserDataPermission 注解，不追加权限条件
				return where;
			}
		} catch (ClassNotFoundException e) {
			log.warn("未找到 Mapper 类，按无权查看处理: {}", className, e);
		}
		// 说明无权查看
		return new HexValue(DENY_CONDITION);
	}
}
