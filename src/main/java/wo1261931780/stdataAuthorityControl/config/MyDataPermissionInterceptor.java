package wo1261931780.stdataAuthorityControl.config;

import com.baomidou.mybatisplus.core.plugins.InterceptorIgnoreHelper;
import com.baomidou.mybatisplus.core.toolkit.PluginUtils;
import com.baomidou.mybatisplus.extension.parser.JsqlParserSupport;
import com.baomidou.mybatisplus.extension.plugins.inner.InnerInterceptor;
import lombok.*;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.statement.delete.Delete;
import net.sf.jsqlparser.statement.insert.Insert;
import net.sf.jsqlparser.statement.select.PlainSelect;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.statement.select.SetOperationList;
import net.sf.jsqlparser.statement.update.Update;
import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;

import java.sql.SQLException;

/**
 * Created by Intellij IDEA.
 * Project:st-dataAuthorityControl
 * Package:wo1261931780.stdataAuthorityControl.config
 *
 * @author liujiajun_junw
 * @Date 2024-05-22-16  星期五
 * @Description 拦截器（JSqlParser 5.x：Select 为抽象基类，PlainSelect / SetOperationList 直接继承 Select）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class MyDataPermissionInterceptor extends JsqlParserSupport implements InnerInterceptor {

	/**
	 * 数据权限处理器
	 */
	private MyDataPermissionHandler dataPermissionHandler;

	@Override
	public void beforeQuery(Executor executor,
	                        MappedStatement ms,
	                        Object parameter,
	                        RowBounds rowBounds,
	                        ResultHandler resultHandler,
	                        BoundSql boundSql) throws SQLException {
		if (InterceptorIgnoreHelper.willIgnoreDataPermission(ms.getId())) {
			return;
		}
		PluginUtils.MPBoundSql mpBs = PluginUtils.mpBoundSql(boundSql);
		mpBs.sql(this.parserSingle(mpBs.sql(), ms.getId()));
	}

	@Override
	protected void processSelect(Select select, int index, String sql, Object obj) {
		if (select instanceof PlainSelect plainSelect) {
			this.setWhere(plainSelect, (String) obj);
		} else if (select instanceof SetOperationList setOperationList) {
			for (Select child : setOperationList.getSelects()) {
				if (child instanceof PlainSelect plainSelect) {
					this.setWhere(plainSelect, (String) obj);
				}
			}
		}
	}

	// 非 SELECT 语句不做数据权限处理，直接放行

	@Override
	protected void processInsert(Insert insert, int index, String sql, Object obj) {
	}

	@Override
	protected void processUpdate(Update update, int index, String sql, Object obj) {
	}

	@Override
	protected void processDelete(Delete delete, int index, String sql, Object obj) {
	}

	/**
	 * 设置 where 条件
	 *
	 * @param plainSelect  查询对象
	 * @param whereSegment 查询条件片段
	 */
	private void setWhere(PlainSelect plainSelect, String whereSegment) {
		Expression sqlSegment = this.dataPermissionHandler.getSqlSegment(plainSelect, whereSegment);
		if (null != sqlSegment) {
			plainSelect.setWhere(sqlSegment);
		}
	}
}
