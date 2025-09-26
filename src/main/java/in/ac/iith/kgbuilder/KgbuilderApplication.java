package in.ac.iith.kgbuilder;

import java.io.BufferedOutputStream;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class KgbuilderApplication {
	@Value("${database.constraints.create:false}")
	boolean createDBConstraints;

	@Value("${database.reset:false}")
	boolean resetDatabase;

	private static Logger logger = LoggerFactory.getLogger(KgbuilderApplication.class);

	public static void main(String[] args) {
		ConfigurableApplicationContext context = SpringApplication.run(KgbuilderApplication.class, args);
		initApplication(context);
	}

	public static void initApplication(ConfigurableApplicationContext context) {
		Driver driver = context.getBean(Driver.class);
		KgbuilderApplication kgbuilderApplication = context.getBean(KgbuilderApplication.class);
		try {
			driver.verifyConnectivity();
			if (kgbuilderApplication.resetDatabase) {
				driver.executableQuery("match (n) detach delete n").execute();
			}
		} catch (Exception exception) {
			logger.error("Cannot connect to database", exception);
			context.close();
			System.exit(1);
		}

		if (kgbuilderApplication.createDBConstraints) {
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

	@Bean(name = "eventInfoFile", destroyMethod = "close")
	public BufferedWriter debugEventsInfo(@Value("${event.debug.output.dir:debug}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "event_info.csv").toAbsolutePath();
		Files.createDirectories(outputFilePath.getParent());
		if (!Files.exists(outputFilePath)) {
			Files.createFile(outputFilePath);
		}
		BufferedWriter writer = new BufferedWriter(new FileWriter(outputFilePath.toFile()));
		writer.write("TimeStamp,EventID,EventType,created/completed\n");
		return writer;
	}

	@Bean(name = "eventMetricsFile", destroyMethod = "close")
	public BufferedWriter debugEventsMetrics(@Value("${event.debug.output.dir:debug}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "event_metrics.csv").toAbsolutePath();
		Files.createDirectories(outputFilePath.getParent());
		if (!Files.exists(outputFilePath)) {
			Files.createFile(outputFilePath);
		}
		BufferedWriter writer = new BufferedWriter(new FileWriter(outputFilePath.toFile()));
		writer.write("TimeStamp,EventID,EventType,QueuingDelay(ns),ExecutionTime(ns),TotalTime(ns)\n");
		return writer;
	}
}
