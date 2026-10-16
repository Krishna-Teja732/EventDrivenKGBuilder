package in.ac.iith.kgbuilder;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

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

	@Bean(name = "eventMetricsFile", destroyMethod = "close")
	public AsynchronousFileWriter debugEventsMetrics(@Value("${event.debug.output.dir}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "event_metrics.csv").toAbsolutePath();
		AsynchronousFileWriter writer = new AsynchronousFileWriter(outputFilePath, true);
		writer.start();
		if (!writer.fileExists()) {
			writer.write("TimeStamp,EventID,EventType,QueuingDelay(ns),ExecutionTime(ns),TotalTime(ns)\n");
		}
		return writer;
	}

	@Bean(name = "eventInfoFile", destroyMethod = "close")
	public AsynchronousFileWriter debugEventsInfo(@Value("${event.debug.output.dir}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "event_info.csv").toAbsolutePath();
		AsynchronousFileWriter writer = new AsynchronousFileWriter(outputFilePath, true);
		writer.start();
		if (!writer.fileExists()) {
			writer.write("TimeStamp,EventID,EventType,EventPhase\n");
		}
		return writer;
	}
}
