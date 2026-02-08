package in.ac.iith.kgbuilder;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.neo4j.driver.Driver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;

import in.ac.iith.kgbuilder.utils.AsynchronousFileWriter;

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
		List<String> nodeTypes = List.of("Host", "ForwardingDevice", "FlowRule", "FlowMatch", "FlowAction",
				"MatchType", "ActionType");
		driver.verifyConnectivity();
		for (String nodeType : nodeTypes) {
			driver.executableQuery(String.format(queryTemplate, nodeType, nodeType, "nodeID")).execute();
		}
		queryTemplate = "CREATE CONSTRAINT %sConstraint FOR ()-[r:%s]->() REQUIRE (r.src, r.dst) IS UNIQUE";
		List<String> relationTypes = List.of("HasFlowRule");
		for (String relationType : relationTypes) {
			driver.executableQuery(String.format(queryTemplate, relationType, relationType)).execute();
		}
	}

	@Bean(name = "eventMetricsFile", destroyMethod = "close")
	public AsynchronousFileWriter debugEventsMetrics(@Value("${event.debug.output.dir:debug}") String outputDir)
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
	public AsynchronousFileWriter debugEventsInfo(@Value("${event.debug.output.dir:debug}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "event_info.csv").toAbsolutePath();
		AsynchronousFileWriter writer = new AsynchronousFileWriter(outputFilePath, true);
		writer.start();
		if (!writer.fileExists()) {
			writer.write("TimeStamp,EventID,EventType,EventPhase\n");
		}
		return writer;
	}

	@Bean(name = "nodeInfoFile", destroyMethod = "close")
	public AsynchronousFileWriter debugNodeInfo(@Value("${event.debug.output.dir:debug}") String outputDir)
			throws IOException {
		Path outputFilePath = Paths.get(outputDir, "node_info.csv").toAbsolutePath();
		AsynchronousFileWriter writer = new AsynchronousFileWriter(outputFilePath, true);
		writer.start();
		if (!writer.fileExists()) {
			writer.write("TimeStamp,EventID,NodeType,NodeID\n");
		}
		return writer;
	}

	@Bean(name = "push-events-vthread-executor")
	public ExecutorService virtualThreadExecutor() {
		return Executors.newVirtualThreadPerTaskExecutor();
	}
}
