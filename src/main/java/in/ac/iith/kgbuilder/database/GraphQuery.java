package in.ac.iith.kgbuilder.database;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import in.ac.iith.kgbuilder.database.schema.nodes.*;
import in.ac.iith.kgbuilder.database.schema.relations.ConnectedTo;
import in.ac.iith.kgbuilder.database.schema.relations.HasFlowRule;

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
	public boolean createGraphNode(HashKGNode kgNode) {
		boolean newNode = false;
		try (Transaction tx = this.graphDB.beginTx()) {
			var result = tx.execute(String.format("MERGE (:%s {nodeID: $nodeID})", kgNode.label()),
					Map.of("nodeID", kgNode.nodeID()));
			if (result.getQueryStatistics().getPropertiesSet() > 0) {
				newNode = true;
			}
			tx.commit();
		} catch (Exception e) {
			this.logger.error("Cannot Create Node", e);
		}
		return newNode;
	}

	/**
	 * Deletes an existing {@link HashKGNode} with given ID
	 */
	public void deleteGraphNode(HashKGNode kgNode) {
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(String.format("MATCH (n:%s {nodeID: $nodeID}) DETACH DELETE n", kgNode.label()),
					Map.of("nodeID", kgNode.nodeID()));
			tx.commit();
		} catch (Exception e) {
			this.logger.error("Cannot Delete node", e);
		}
	}

	/**
	 * Adds the {@link FlowRule} to the given {@link ForwardingDevice}. This
	 * function assumes that the FlowRule node alread exists.
	 */
	public void addFlowRuleToForwardingDevice(HasFlowRule hasFlowRule) {
		var forwardingDevice = hasFlowRule.forwardingDevice();
		var flowRule = hasFlowRule.flowRule();
		var queryTemplate = String.format("MATCH (fd:%s {nodeID: $fdID})\n", forwardingDevice.label()) +
				String.format("MATCH (fr:%s {nodeID: $frID})\n", flowRule.label()) +
				String.format("MERGE (fd)-[:%s {relationID: $relationID, priority: $priority}]->(fr)",
						hasFlowRule.type());

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("relationID", hasFlowRule.relationID(),
					"priority", hasFlowRule.priority(),
					"fdID", forwardingDevice.nodeID(),
					"frID", flowRule.nodeID()));
			tx.commit();
		} catch (Exception e) {
			this.logger.error("Cannot create HasFlowRule relation", e);
		}
	}

	/**
	 * Deletes the {@link FlowRule} from the the given {@link ForwardingDevice}.
	 * This function does not delete the FlowRule Node instead deletes the
	 * HasFlowRule relation from the ForwardingDevice to the FlowRule
	 */
	public void deleteFlowRuleUsingMatchID(HasFlowRule hasFlowRule) {
		var forwardingDevice = hasFlowRule.forwardingDevice();
		var flowMatch = hasFlowRule.flowRule();
		var queryTemplate = String.format("MATCH (fd:%s {nodeID: $fdID})\n", forwardingDevice.label()) +
				String.format("MATCH (fm:%s {nodeID: $fmID})\n", flowMatch.label()) +
				String.format(
						"MATCH (fd)-[r:%s {priority: $priority}]->()->[:HasMatch]->(fm)\n",
						hasFlowRule.type())
				+
				String.format("DELETE r");

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("relationID", hasFlowRule.relationID(),
					"priority", hasFlowRule.priority(),
					"fdID", forwardingDevice.nodeID(),
					"fmID", flowMatch.nodeID()));
			tx.commit();
		}
	}

	/**
	 * Deletes the {@link FlowRule} from the the given {@link ForwardingDevice}.
	 * This function does not delete the FlowRule Node instead deletes the
	 * HasFlowRule relation from the ForwardingDevice to the FlowRule
	 */
	public void deleteFlowRuleUsingFlowRuleID(HasFlowRule hasFlowRule) {
		var queryTemplate = String.format(
				"MATCH ()-[r:%s {relationID: $relationID, priority: $priority}]->(fr)\n",
				hasFlowRule.type())
				+
				String.format("DELETE r");

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("relationID", hasFlowRule.relationID(),
					"priority", hasFlowRule.priority()));
			tx.commit();
		} catch (Exception e) {
			this.logger.error("Cannot delete HasFlowRule relation", e);
		}
	}

	/**
	 * Creates HasFlowMatch and HasFlowAction relations
	 */
	public void createFlowRule(FlowRule flowRule, FlowMatch flowMatch, FlowAction flowAction) {
		String queryTemplate = String.format("MATCH (fr:%s {nodeID: $frID})\n", flowRule.label()) +
				String.format("MATCH (fm:%s {nodeID: $fmID})\n", flowMatch.label()) +
				String.format("MATCH (fa:%s {nodeID: $faID})\n", flowAction.label()) +
				String.format("MERGE (fr)-[:HasFlowMatch]->(fm)\n") +
				String.format("MERGE (fr)-[:HasFlowAction]->(fa)");

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("frID", flowRule.nodeID(),
					"fmID", flowMatch.nodeID(),
					"faID", flowAction.nodeID()));
			tx.commit();
		} catch (Exception e) {
			this.logger.error("Cannot create HasFlowMatch and HasFlowAction relation");
		}
	}

	/**
	 * Creates a {@link MatchType} node and adds relation beteween {@link FlowMatch}
	 * node and the newly created node
	 */
	public void createMatchType(MatchType matchType, FlowMatch flowMatch) {
		String queryTemplate = String.format("MATCH (fm:%s {nodeID: $fmID})\n", flowMatch.label())
				+ String.format(
						"MERGE (mt:%s {nodeID: $mtID, matchField: $matchField, matchValue: $matchValue})\n",
						matchType.label())
				+
				String.format("MERGE (fm)-[:HasMatchType]->(mt)");

		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("mtID", matchType.nodeID(),
					"fmID", flowMatch.nodeID(),
					"matchField", matchType.matchField(),
					"matchValue", matchType.matchValue()));
			tx.commit();
		} catch (Exception e) {
			this.logger.error("Cannot create match type", e);
		}
	}

	/**
	 * Creates a {@link ActionType} node and adds relation beteween
	 * {@link FlowAction} node and the newly created node
	 */
	public void createActionType(ActionType actionType, int order, FlowAction flowAction) {
		String queryTemplate = String.format("MATCH (fa:%s {nodeID: $faID})\n", flowAction.label())
				+ String.format(
						"MERGE (at:%s {nodeID: $atID, actionAttribute: $actionAttribute, actionType: $actionType})\n",
						actionType.label())
				+
				String.format("MERGE (fa)-[:HasActionType {order: $order}]->(at)");
		try (Transaction tx = this.graphDB.beginTx()) {
			tx.execute(queryTemplate, Map.of("atID", actionType.nodeID(),
					"faID", flowAction.nodeID(),
					"actionAttribute", actionType.actionAttribute(),
					"actionType", actionType.actionType(),
					"order", order));
			tx.commit();
		} catch (Exception e) {
			this.logger.error("Cannot create action type", e);
		}

	}

	/**
	 * Creates ConnectedTo relation from src
	 * {@link ForwardingDevice} to dst {@link ForwardingDevice}. This does not
	 * create the relation if if the either the src or dst ForwardingDevice
	 * does not exist
	 */
	public void createLink(ConnectedTo link) {
		var src = link.srcDevice();
		var dst = link.dstDevice();
		// NOTE: Change in new impl, currenly when using different queuces for each
		// forwarding device, could cause dst node to not exist
		var queryTemplate = String.format("MATCH (src:%s {nodeID: $srcNodeID})\n", src.label()) +
				String.format("MERGE (dst:%s {nodeID: $dstNodeID})\n", dst.label()) +
				String.format("MERGE (src)-[:%s {relationID: $relationID, src_port: $src_port, dst_port: $dst_port}]->(dst)",
						link.type());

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
		var queryTemplate = String.format("MATCH (src:%s {nodeID: $srcNodeID})\n", src.label()) +
				String.format("MATCH (dst:%s {nodeID: $dstNodeID})\n", dst.label()) +
				String.format("MATCH (src)-[r:%s {relationID: $relationID}]->(dst)\n", link.type()) +
				String.format("DELETE r");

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
		var queryTemplate = String.format("MATCH (fd:%s {nodeID: $fdID})\n", forwardingDevice.label()) +
				String.format("MERGE (h:%s {nodeID: $hID})\n", host.label()) +
				String.format("MERGE (fd)-[:ConnectedTo {src_port: $src_port, relationID: $srcRelID}]->(h)\n")
				+
				String.format("MERGE (h)-[:ConnectedTo {dst_port: $dst_port, relationID: $dstRelID}]->(fd)\n");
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
