package in.ac.iith.kgbuilder.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import in.ac.iith.kgbuilder.database.schema.nodes.*;
import in.ac.iith.kgbuilder.database.schema.relations.ConnectedTo;

import java.util.Map;

import org.neo4j.dbms.api.DatabaseManagementService;
import org.neo4j.graphdb.GraphDatabaseService;
import org.neo4j.graphdb.Transaction;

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
		} catch (Exception e) {
			this.logger.error("Cannot Create Node", e);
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
		} catch (Exception e) {
			this.logger.error("Cannot Delete node", e);
		}
	}

	/**
	 * Creates all nodes representing a flow rule and add it to the forwarding
	 * device.
	 */
	public void createFlowRule(Map<String, Object> params) {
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
		} catch (Exception e) {
			this.logger.error("Cannot Create Flow rule", e);
		}
	}

	/**
	 * Deletes the {@link FlowRule} from the the given {@link ForwardingDevice}.
	 * This function does not delete the FlowRule Node instead deletes the
	 * HasFlowRule relation from the ForwardingDevice to the FlowRule
	 */
	public void deleteFlowRuleUsingFlowRuleID(Map<String, Object> params) {
		var queryTemplate = "MATCH ()-[r:HasFlowRule {relationID: $HasFlowRuleRelationID}]->() DELETE r";
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, params);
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
		} catch (Exception e) {
			this.logger.error("Cannot create ConnectedTo relation", e);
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
		} catch (Exception e) {
			this.logger.error("Cannot delete ConnectedTo relation", e);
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
		} catch (Exception e) {
			this.logger.error("Cannot create Connected to relation for host", e);
		}
	}

}
