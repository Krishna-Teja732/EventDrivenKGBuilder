package in.ac.iith.kgbuilder.database;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.neo4j.dbms.api.DatabaseManagementService;
import org.neo4j.graphdb.GraphDatabaseService;
import org.neo4j.graphdb.Transaction;
import org.neo4j.graphdb.TransientFailureException;

import in.ac.iith.kgbuilder.database.schema.nodes.*;
import in.ac.iith.kgbuilder.database.schema.relations.ConnectedTo;

public abstract class GraphQuery {

	protected final DatabaseManagementService managementService;

	protected GraphDatabaseService graphDB;

	protected final Logger logger;

	public GraphQuery(DatabaseManagementService managementService, GraphDatabaseService graphDB) {
		this.graphDB = graphDB;
		this.managementService = managementService;
		this.logger = LoggerFactory.getLogger(GraphQuery.class);
	}

	/**
	 * Create a new {@link HashKGNode} with the given ID.
	 * No operations are performed if node with given ID exists.
	 * Returns true, if new node is created, false if node already exists
	 */
	public void createForwardingDevice(ForwardingDevice forwardingDevice) {
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute("MERGE (:ForwardingDevice {nodeID: $nodeID})",
					Map.of("nodeID", forwardingDevice.nodeID()));
			tx.commit();
		}
	}

	/**
	 * Deletes an existing {@link HashKGNode} with given ID
	 */
	public void deleteFowardingDevice(ForwardingDevice forwardingDevice) {
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute("MATCH (n:ForwardingDevice {nodeID: $nodeID}) DETACH DELETE n",
					Map.of("nodeID", forwardingDevice.nodeID()));
			tx.commit();
		}
	}

	/**
	 * Creates all nodes representing a flow rule and add it to the forwarding
	 * device.
	 */
	public void createFlowRule(Map<String, Object> params)
			throws TransientFailureException {
		String queryTemplate = "WITH $MatchType as MatchType, $ActionType as ActionType\n" +
				"MATCH (fd:ForwardingDevice {nodeID: $ForwardingDeviceNodeID})\n" +
				"MERGE (fr:FlowRule {nodeID: $FlowRuleNodeID})\n" +
				"MERGE (fm:FlowMatch {nodeID: $FlowMatchNodeID})\n" +
				"MERGE (fa:FlowAction {nodeID: $FlowActionNodeID})" +
				"MERGE (fd)-[:HasFlowRule {relationID: $HasFlowRuleRelationID, priority: $FlowRulePriority}]->(fr)\n"
				+
				"MERGE (fr)-[:HasFlowMatch]->(fm)\n" +
				"MERGE (fr)-[:HasFlowAction]->(fa)\n" +
				"FOREACH (mt in MatchType | MERGE(mtn:MatchType {nodeID: mt.nodeID, matchField: mt.matchField, matchValue: mt.matchValue})\n"
				+
				"MERGE (fm)-[:HasMatchType]->(mtn))\n"
				+
				"FOREACH (at in ActionType | MERGE(atn:ActionType {nodeID: at.nodeID, actionType: at.actionType, actionAttribute: at.actionAttribute})\n"
				+
				"MERGE (fa)-[:HasActionType {order: at.order}]->(atn))";
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, params);
			tx.commit();
		}
	}

	/**
	 * Deletes the {@link FlowRule} from the the given {@link ForwardingDevice}.
	 * This function does not delete the FlowRule Node instead deletes the
	 * HasFlowRule relation from the ForwardingDevice to the FlowRule
	 */
	public void deleteFlowRuleUsingFlowRuleID(Map<String, Object> params) throws TransientFailureException {
		var queryTemplate = "MATCH ()-[r:HasFlowRule {relationID: $HasFlowRuleRelationID}]->() DELETE r";
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, params);
			tx.commit();
		}
	}

	/**
	 * Deletes the {@link FlowRule} from the the given {@link ForwardingDevice}.
	 * This function does not delete the FlowRule Node instead deletes the
	 * HasFlowRule relation from the ForwardingDevice to the FlowRule
	 */
	public void deleteFlowRuleUsingMatchTypes(Map<String, Object> params) {
		// TODO: Current impl does not check if the FlowMatch has the exact same
		// matchtypes as in params. Example params could have match_type = {eth_dst:
		// 'val'}, but the flow rule in the KG that has two match types {eth_dst:
		// 'val'}, {in_port: 1} will also be matched in the current implementation
		List<Map<String, String>> matchTypes = (List<Map<String, String>>) params.get("MatchType");
		String eth_dst = "", eth_src = "", in_port = "";
		for (Map<String, String> matchType : matchTypes) {
			switch (matchType.get("matchField")) {
				case "eth_dst" -> eth_dst = matchType.get("matchValue");
				case "eth_src" -> eth_src = matchType.get("matchValue");
				case "in_port" -> in_port = matchType.get("matchValue");
			}
		}

		String queryTemplate = "MATCH (s:ForwardingDevice {nodeID: $ForwardingDeviceNodeID})\n"
				+ "MATCH (s)-[r:HasFlowRule {priority: $FlowRulePriority}]->(fr)-[:HasFlowMatch]->(fm)\n"
				+ "MATCH (fr)-[:HasFlowAction]->(fa)-[:HasActionType]->(at)\n"
				+ "MATCH (fm)-[:HasMatchType]->(mt1:MatchType {matchField: \"eth_dst\", matchValue: $eth_dst})\n";

		if (!eth_src.equals(""))
			queryTemplate = queryTemplate
					+ "MATCH (fm)-[:HasMatchType]->(mt2:MatchType {matchField: \"eth_src\", matchValue: $eth_src})\n";
		else if (!in_port.equals(""))
			queryTemplate = queryTemplate
					+ "MATCH (fm)-[:HasMatchType]->(mt2:MatchType {matchField: \"in_port\", matchValue: $in_port})\n";

		if (!eth_src.equals("") || !in_port.equals(""))
			queryTemplate = queryTemplate
					+ "DETACH DELETE fr, fm, mt1, mt2, fa, at";
		else
			queryTemplate = queryTemplate
					+ "DETACH DELETE fr, fm, mt1, fa, at";

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("ForwardingDeviceNodeID", params.get("ForwardingDeviceNodeID"),
					"FlowRulePriority", params.get("FlowRulePriority"),
					"eth_dst", eth_dst,
					"eth_src", eth_src,
					"in_port", in_port));
			tx.commit();
		}
	}

	/**
	 * Creates ConnectedTo relation from src
	 * {@link ForwardingDevice} to dst {@link ForwardingDevice}. This does not
	 * create the relation if if the either the src or dst ForwardingDevice
	 * does not exist
	 */
	public void createLink(ConnectedTo link) {
		HashKGNode src = link.srcDevice();
		HashKGNode dst = link.dstDevice();
		var queryTemplate = "MATCH (src:ForwardingDevice {nodeID: $srcNodeID})\n" +
				"MATCH (dst:ForwardingDevice {nodeID: $dstNodeID})\n" +
				"MERGE (src)-[:ConnectedTo {relationID: $relationID, src_port: $src_port, dst_port: $dst_port}]->(dst)";

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of(
					"srcNodeID", src.nodeID(),
					"dstNodeID", dst.nodeID(),
					"relationID", link.relationID(),
					"src_port", link.src_port(),
					"dst_port", link.dst_port()));
			tx.commit();
		}
	}

	/**
	 * Deletes ConnectedTo relation from src
	 * {@link ForwardingDevice} to dst {@link ForwardingDevice} if it exists
	 */
	public void deleteLink(ConnectedTo link) {
		var src = link.srcDevice();
		var dst = link.dstDevice();
		var queryTemplate = "MATCH (src:ForwardingDevice {nodeID: $srcNodeID})\n" +
				"MATCH (dst:ForwardingDevice {nodeID: $dstNodeID})\n" +
				"MATCH (src)-[r:ConnectedTo {relationID: $relationID}]->(dst)\n" +
				"DELETE r";

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of(
					"srcNodeID", src.nodeID(),
					"dstNodeID", dst.nodeID(),
					"relationID", link.relationID()));
			tx.commit();
		}
	}

	/**
	 * Creates ConnectedTo to and from Host and ForwardingDevice
	 */
	public void createHostLink(ConnectedTo hostLink, ConnectedTo fdLink) {
		var host = hostLink.srcDevice();
		var forwardingDevice = hostLink.dstDevice();
		var queryTemplate = "MATCH (fd:ForwardingDevice {nodeID: $fdID})\n" +
				"MERGE (h:Host {nodeID: $hID})\n" +
				"MERGE (fd)-[:ConnectedTo {src_port: $src_port, relationID: $srcRelID}]->(h)\n" +
				"MERGE (h)-[:ConnectedTo {dst_port: $dst_port, relationID: $dstRelID}]->(fd)\n";
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("fdID", forwardingDevice.nodeID(),
					"hID", host.nodeID(),
					"src_port", fdLink.src_port(),
					"srcRelID", fdLink.relationID(),
					"dst_port", hostLink.dst_port(),
					"dstRelID", hostLink.relationID()));
			tx.commit();
		}
	}

}
