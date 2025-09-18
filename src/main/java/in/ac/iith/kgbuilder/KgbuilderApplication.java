package in.ac.iith.kgbuilder;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class KgbuilderApplication {
	@Value("${database.constraints.create}")
	boolean createDBConstraints;

	private static Logger logger = LoggerFactory.getLogger(KgbuilderApplication.class);

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(KgbuilderApplication.class, args);
		Driver driver = context.getBean(Driver.class);
		try {
			driver.verifyConnectivity();
		} catch (Exception exception) {
			logger.error("Cannot connect to database", exception);
			context.close();
			System.exit(1);
		}

		if (context.getBean(KgbuilderApplication.class).createDBConstraints) {
			try {
				initDatabaseConstraints(context.getBean(Driver.class));
			} catch (Exception exception) {
				logger.error("Creating database constraints failed", exception);
				context.close();
				System.exit(1);
			}
		}
	}

	public static void initDatabaseConstraints(Driver driver) {
		String queryTemplate = "CREATE CONSTRAINT %sConstraint FOR (node:%s) REQUIRE node.%s IS UNIQUE";
		List<String> nodeTypes = List.of("Host", "FlowTable", "FlowRule", "FlowMatch", "FlowAction",
				"MatchType", "ActionType");
		driver.verifyConnectivity();
		driver.executableQuery(
				String.format(queryTemplate, "OpenFlowSwitch", "OpenFlowSwitch", "datapathID"))
				.execute();
		for (String nodeType : nodeTypes) {
			driver.executableQuery(String.format(queryTemplate, nodeType, nodeType, "nodeID")).execute();
		}
	}

}
