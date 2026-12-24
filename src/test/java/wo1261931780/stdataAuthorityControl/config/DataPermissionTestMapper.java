package wo1261931780.stdataAuthorityControl.config;

import java.util.List;

/**
 * 测试用 Mapper 接口：提供带注解和不带注解的方法，供数据权限处理器反射读取。
 */
interface DataPermissionTestMapper {

	@UserDataPermission
	List<Object> selectAnnotated();

	List<Object> selectWithoutAnnotation();
}
