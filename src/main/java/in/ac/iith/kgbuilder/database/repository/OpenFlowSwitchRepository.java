package in.ac.iith.kgbuilder.database.repository;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import in.ac.iith.kgbuilder.database.schema.nodes.OpenFlowSwitch;

public interface OpenFlowSwitchRepository extends Neo4jRepository<OpenFlowSwitch, Long> {

	/**
	 * Creates a switch node with given datapath id
	 **/
	@Query("MERGE (:OpenFlowSwitch {datapathID: $datapathID})")
	public void createSwitch(Long datapathID);

	/**
	 * Deletes a switch node with given datapath id and all its FlowTables
	 **/
	@Query("MATCH (s:OpenFlowSwitch {datapathID: $datapathID})-[:HasFlowTable]->(table)\n"
			+ "DETACH DELETE s, table")
	public void deleteSwitch(Long datapathID);

	/**
	 * Adds the FlowRule to the FlowTable of the given switch. This function
	 * assumes that the FlowRule node alread exists.
	 **/
	@Query("MATCH (s:OpenFlowSwitch {datapathID: $datapathID})\n"
			+ "MATCH (rule:FlowRule {nodeID: $flowRuleNodeID})\n"
			+ "MERGE (table:FlowTable {tableID: $tableID, datapathID: $datapathID, nodeID: :#{#datapathID +\":\"+ #tableID}})\n"
			+ "MERGE (s)-[:HasFlowTable]->(table)\n"
			+ "MERGE (table)-[r:HasFlowRule {priority: $priority, src_node: :#{#datapathID +\":\"+ #tableID}, dst_node: $flowRuleNodeID}]->(rule)")
	public void addFlowRuleToSwitch(Long datapathID, int priority,
			Long tableID,
			String flowRuleNodeID);

	/**
	 * Deletes the flowrule from the FlowTable of the given switch. This function
	 * does not delete the FlowRule Node instead deletes the HasFlowRule relation
	 * from the FlowTable to the FlowRule
	 **/
	@Query("MATCH (s:OpenFlowSwitch {datapathID: $datapathID})\n"
			+ "MATCH (s)-[:HasFlowTable]->(table:FlowTable {nodeID: :#{#datapathID +\":\"+ #tableID}})\n"
			+ "MATCH (table)-[r:HasFlowRule {priority: $priority}]->()-[:HasMatch]->(:FlowMatch {nodeID: $matchNodeID})\n"
			+ "DELETE r")
	public void deleteFlowRuleFromSwitch(Long datapathID,
			int priority,
			Long tableID,
			String matchNodeID);

	/**
	 * Checks if a FlowRule node with given ID exists
	 */
	@Query("RETURN EXISTS {(:FlowRule {nodeID: $flowRuleNodeID})}")
	public Boolean flowRuleExists(String flowRuleNodeID);

	/**
	 * Creates a FlowRule Node. The child nodes (FlowAction and FlowMatch) will not
	 * be created if it does not already exists
	 */
	@Query("MATCH (fmatch:FlowMatch {nodeID: $flowMatchNodeID}) where fmatch is not null\n"
			+ "MATCH (faction:FlowAction {nodeID: $flowActionNodeID}) where faction is not null\n"
			+ "MERGE (frule:FlowRule {nodeID: $flowRuleNodeID})\n"
			+ "MERGE (frule)-[:HasMatch]->(fmatch)\n"
			+ "MERGE (frule)-[:HasAction]->(faction)\n")
	public void createFlowRule(String flowRuleNodeID, String flowMatchNodeID, String flowActionNodeID);

	/*
	 * Checks if a FlowMatch node with given ID exists
	 */
	@Query("RETURN EXISTS {(:FlowMatch {nodeID: $flowMatchNodeID})} as predicate")
	public Boolean flowMatchExists(String flowMatchNodeID);

	/**
	 * Creates a FlowMatch node with the given node ID. This does not create the
	 * MatchType nodes or the hasMatchType relations
	 **/
	@Query("MERGE (:FlowMatch {nodeID: $flowMatchNodeID})")
	public void createFlowMatch(String flowMatchNodeID);

	/*
	 * Checks if a FlowMatch node with given ID exists
	 */
	@Query("RETURN EXISTS {(:FlowAction {nodeID: $flowActionNodeID})} as predicate")
	public Boolean flowActionExists(String flowActionNodeID);

	/**
	 * Creates a FlowAction node with the given node ID. This does not create the
	 * ActionType nodes or the hasActionType relations
	 **/
	@Query("MERGE (:FlowAction {nodeID: $flowActionNodeID})")
	public void createFlowAction(String flowActionNodeID);

	/**
	 * Creates a MatchType node and adds relation beteween FlowMatch node and the
	 * newly created MatchType node
	 **/
	@Query("MATCH (fmatch:FlowMatch {nodeID: $flowMatchNodeID}) where fmatch is not null\n"
			+ "MERGE (mtype:MatchType {matchField: $matchField, matchValue: $matchValue, nodeID: $matchTypeNodeID})\n"
			+ "MERGE (fmatch)-[:HasMatchType]->(mtype)\n")
	public void createMatchType(String matchField,
			String matchValue,
			String matchTypeNodeID,
			String flowMatchNodeID);

	/**
	 * Creates a ActionType node and adds relation beteween FlowAction node and the
	 * newly created ActionType node
	 **/
	@Query("MATCH (faction:FlowAction {nodeID: $flowActionNodeID}) where faction is not null\n"
			+ "MERGE (atype:ActionType {actionType: $actionType, actionAttribute: $actionAttribute, nodeID: $actionTypeNodeID})\n"
			+ "MERGE (faction)-[:HasActionType {order: $order}]->(atype)")
	public void createActionType(String actionType,
			String actionAttribute,
			String actionTypeNodeID,
			int order,
			String flowActionNodeID);

	/*
	 * Creates ConnectedToSwitch relation from src switch to dst switch. This does
	 * not create the relation if if the src switch does not exist. If the
	 * destination switch does not exist, the destination switch node will be
	 * created and the link is added to it
	 */
	@Query("MATCH (src:OpenFlowSwitch {datapathID: $src_dpid})\n"
			+ "MERGE (dst:OpenFlowSwitch {datapathID: $dst_dpid})\n"
			+ "MERGE (src)-[link:ConnectedToSwitch {src_port: $src_port, dst_port: $dst_port}]->(dst)")
	public void createLink(Long src_dpid, Long src_port, Long dst_dpid, Long dst_port);

	/*
	 * Deletes ConnectedToSwitch relation from src switch to dst switch if it exists
	 */
	@Query("MATCH (src:OpenFlowSwitch {datapathID: $src_dpid}) where src is not null\n"
			+ "MATCH (dst:OpenFlowSwitch {datapathID: $dst_dpid}) where dst is not null\n"
			+ "MATCH (src)-[link:ConnectedToSwitch {src_port: $src_port, dst_port: $dst_port}]->(dst)\n"
			+ "DELETE link")
	public void deleteLink(Long src_dpid, Long src_port, Long dst_dpid, Long dst_port);

	/*
	 * Creates ConnectedToSwitch and ConnectedToHost relations between host and
	 * switch.
	 */
	@Query("MATCH (switch:OpenFlowSwitch {datapathID: $datapathID})\n"
			+ "MERGE (host:Host {nodeID: $mac})\n"
			+ "MERGE (host)-[:ConnectedToSwitch {dst_port: $datapathPort}]->(switch)\n"
			+ "MERGE (switch)-[:ConnectedToHost {src_port: $datapathPort}]->(host)")
	public void createHost(String mac, Long datapathID, Long datapathPort);
}
