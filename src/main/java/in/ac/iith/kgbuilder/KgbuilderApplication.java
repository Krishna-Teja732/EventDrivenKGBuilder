package in.ac.iith.kgbuilder;

import java.time.Duration;
import java.util.List;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.neo4j.driver.Driver;
import org.neo4j.driver.exceptions.TransientException;

@SpringBootApplication
public class KgbuilderApplication {

	@Value("${database.reset:false}")
	boolean resetDatabase;

	private final static Logger logger = LogManager.getLogger(KgbuilderApplication.class);

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(KgbuilderApplication.class, args);
		initApplication(context);
	}

	public static void initApplication(ConfigurableApplicationContext context) {
		Driver driver = context.getBean(Driver.class);
		KgbuilderApplication kgbuilderApplication = context.getBean(KgbuilderApplication.class);
		try {
			driver.verifyConnectivity();
		} catch (Exception exception) {
			logger.error("Cannot connect to database", exception);
			context.close();
			System.exit(1);
		}

		try {
			logger.info("Initializing Database");
			if (kgbuilderApplication.resetDatabase) {
				driver.session().run(
						"MATCH (n) CALL {WITH n DETACH DELETE n} IN TRANSACTIONS OF 10000 ROWS;")
						.consume();
			}
			initDatabaseConstraints(context.getBean(Driver.class));
			logger.info("Database Initialized");
		} catch (Exception exception) {
			logger.error("Database reset/Creating constraints failed", exception);
			context.close();
			System.exit(1);
		}
	}

	public static void initDatabaseConstraints(Driver driver) {
		String queryTemplate = "CREATE CONSTRAINT %sConstraint IF NOT EXISTS FOR (node:%s) REQUIRE node.%s IS UNIQUE";
		List<String> nodeTypes = List.of("Host", "ForwardingDevice", "FlowRule", "FlowMatch", "FlowAction",
				"MatchType", "ActionType");
		driver.verifyConnectivity();
		for (String nodeType : nodeTypes) {
			driver.executableQuery(String.format(queryTemplate, nodeType, nodeType, "nodeID")).execute();
		}
		queryTemplate = "CREATE CONSTRAINT %sConstraint IF NOT EXISTS FOR ()-[r:%s]->() REQUIRE (r.src, r.dst) IS UNIQUE";
		List<String> relationTypes = List.of("HasFlowRule");
		for (String relationType : relationTypes) {
			driver.executableQuery(String.format(queryTemplate, relationType, relationType)).execute();
		}
	}

	@Bean(name = "eventRetryTemplate")
	public RetryTemplate createEventRetryPolicy(
			@Value("${event.retry.maxtries}") int maxtries,
			@Value("${event.retry.delay}") int delay,
			@Value("${event.retry.jitter}") int jitter,
			@Value("${event.retry.multiplier}") float multiplier,
			@Value("${event.retry.maxdelay}") int maxdelay) {

		var policy = RetryPolicy.builder()
				.predicate((exception) -> {
					for (Throwable e = exception; e != null; e = e.getCause()) {
						if (e instanceof TransientException)
							return true;
						if (e.getCause() == e)
							break;
					}
					return false;
				})
				.maxRetries(maxtries)
				.delay(Duration.ofMillis(delay))
				.jitter(Duration.ofMillis(jitter))
				.multiplier(multiplier)
				.maxDelay(Duration.ofMillis(maxdelay))
				.build();

		return new RetryTemplate(policy);
	}
}
