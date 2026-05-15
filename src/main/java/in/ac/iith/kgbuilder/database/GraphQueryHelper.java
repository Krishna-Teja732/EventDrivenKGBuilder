package in.ac.iith.kgbuilder.database;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.neo4j.configuration.GraphDatabaseSettings;
import org.neo4j.configuration.connectors.BoltConnector;
import org.neo4j.configuration.helpers.SocketAddress;
import org.neo4j.dbms.api.DatabaseManagementService;
import org.neo4j.dbms.api.DatabaseManagementServiceBuilder;
import org.neo4j.graphdb.GraphDatabaseService;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Service
public class GraphQueryHelper extends GraphQuery {

	public GraphQueryHelper(
			@Value("${neo4j.dir:run/neo4j}") String dataDir,
			@Value("${neo4j.name:neo4j}") String dbName,
			@Value("${neo4j.bolt:false}") boolean boltEnabled,
			@Value("${neo4j.http:false}") boolean httpEnabled,
			@Value("${neo4j.auth.username:neo4j}") String username,
			@Value("${neo4j.auth.password:defaultGraphDB}") String password,
			@Value("${neo4j.reset:true}") boolean resetDatabaseOnStartup,
			@Value("${event.concurrent.max:1000}") int maxTransactions,
			@Value("${neo4j.pagecache:20}") long pageCache,
			@Value("${neo4j.heap:10}") long heap) throws IOException {
		Path dataDirPath = Path.of(dataDir);
		if (!dataDirPath.isAbsolute()) {
			dataDirPath = dataDirPath.toAbsolutePath();
		}
		if (resetDatabaseOnStartup) {
			FileSystemUtils.deleteRecursively(dataDirPath);
		}

		// TODO: Configure auth
		DatabaseManagementService managementService = new DatabaseManagementServiceBuilder(dataDirPath)
				.setConfig(GraphDatabaseSettings.initial_default_database, dbName)
				.setConfig(GraphDatabaseSettings.max_concurrent_transactions, maxTransactions)
				.setConfig(GraphDatabaseSettings.pagecache_memory, pageCache * 1000L * 1000L * 1000L)
				.setConfig(GraphDatabaseSettings.pagecache_direct_io, true)
				.setConfig(GraphDatabaseSettings.pagecache_async_io, true)
				.setConfig(GraphDatabaseSettings.dense_node_threshold, 1)
				.setConfig(GraphDatabaseSettings.memory_transaction_database_max_size,
						heap * 1000L * 1000L * 1000L)
				.setConfig(BoltConnector.enabled, boltEnabled)
				.setConfig(BoltConnector.listen_address, new SocketAddress("localhost", 7687))
				.build();

		GraphDatabaseService graphDB = managementService.database(dbName);
		super(managementService, graphDB);

		if (boltEnabled) {
			this.logger.warn("Bolt is enabled. Authentication is not configured");
		}
		this.logger.info("Graph DB Started");
	}

	@PostConstruct
	public void initDatabase() {
		this.logger.info("Initializing node/relation constraints");

		String queryTemplate = "CREATE CONSTRAINT %sConstraint IF NOT EXISTS FOR (node:%s) REQUIRE node.%s IS UNIQUE";
		List<String> nodeTypes = List.of("Host", "ForwardingDevice", "FlowRule", "FlowMatch",
				"FlowAction",
				"MatchType", "ActionType");
		for (String nodeType : nodeTypes) {
			this.graphDB.executeTransactionally(String.format(queryTemplate, nodeType, nodeType, "nodeID"));
		}

		queryTemplate = "CREATE CONSTRAINT %sConstraint IF NOT EXISTS FOR ()-[r:%s]->() REQUIRE (r.relationID) IS UNIQUE";
		List<String> relationTypes = List.of("HasFlowRule", "ConnectedTo");
		for (String relationType : relationTypes) {
			this.graphDB.executeTransactionally(String.format(queryTemplate, relationType, relationType));
		}

		this.logger.info("Initialized node/relation constraints");
	}

	@PreDestroy
	public void shutdown() {
		this.logger.info("Shutting down Graph DB");
		this.managementService.shutdown();
		this.logger.info("Graph DB shutdown complete");
	}
}
