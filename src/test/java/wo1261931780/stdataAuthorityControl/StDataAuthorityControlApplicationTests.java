package wo1261931780.stdataAuthorityControl;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.autoconfigure.exclude=org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
class StDataAuthorityControlApplicationTests {

	@Test
	void contextLoads() {
	}

}
