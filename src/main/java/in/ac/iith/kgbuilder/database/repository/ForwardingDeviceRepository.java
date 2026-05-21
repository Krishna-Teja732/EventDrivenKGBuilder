package in.ac.iith.kgbuilder.database.repository;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;

import in.ac.iith.kgbuilder.database.schema.nodes.ForwardingDevice;

public interface ForwardingDeviceRepository extends Neo4jRepository<ForwardingDevice, String> {

	/**
	 * Creates a ForwardingDevice node with given datapath id
	 **/
	@Query("MERGE (:ForwardingDevice {nodeID: $nodeID})")
	public void createForwardingDevice(String nodeID);

	/**
	 * Deletes a ForwardingDevice node with given datapath id
	 **/
	@Query("MATCH (s:ForwardingDevice {nodeID: $nodeID})\n"
			+ "DETACH DELETE s")
	public void deleteForwardingDevice(String nodeID);

	/**
	 * Adds the FlowRule to the given ForwardingDevice. This function
	 * assumes that the FlowRule node alread exists.
	 **/
	@Query("MATCH (s:ForwardingDevice {nodeID: $forwardingDeviceID})\n"
			+ "MATCH (rule:FlowRule {nodeID: $flowRuleNodeID})\n"
			+ "MERGE (s)-[r:HasFlowRule {priority: $priority, src: $forwardingDeviceID, dst: $flowRuleNodeID}]->(rule)")
	public void addFlowRuleToForwardingDevice(String forwardingDeviceID, int priority, String flowRuleNodeID);

	/**
	 * Deletes the flowrule from the the given ForwardingDevice. This function
	 * does not delete the FlowRule Node instead deletes the HasFlowRule relation
	 * from the ForwardingDevice to the FlowRule
	 **/
	@Query("MATCH (s:ForwardingDevice {nodeID: $forwardingDeviceID})\n"
			+ "MATCH (s)-[r:HasFlowRule {priority: $priority}]->(fr)\n"
			+ "MATCH (fr)-[HasFlowMatch]->(fm)\n"
			+ "MATCH (fr)-[:HasFlowAction]->(fa)-[:HasActionType]->(at)\n"
			+ "MATCH (fm)-[:HasMatchType]->(dst:MatchType {matchField: \"eth_dst\", matchValue: $eth_dst})\n"
			+ "MATCH (fm)-[:HasMatchType]->(inp:MatchType {matchField: \"in_port\", matchValue: $in_port})\n"
			+ "DETACH DELETE fr, fm, dst, inp, fa, at")
	public void deleteFlowRuleDstInp(String forwardingDeviceID, int priority, String eth_dst,
			String in_port);

	/**
	 * Deletes the flowrule from the the given ForwardingDevice. This function
	 * does not delete the FlowRule Node instead deletes the HasFlowRule relation
	 * from the ForwardingDevice to the FlowRule
	 **/
	@Query("MATCH (s:ForwardingDevice {nodeID: $forwardingDeviceID})\n"
			+ "MATCH (s)-[r:HasFlowRule {priority: $priority}]->(fr)\n"
			+ "MATCH (fr)-[HasFlowMatch]->(fm)\n"
			+ "MATCH (fr)-[:HasFlowAction]->(fa)-[:HasActionType]->(at)\n"
			+ "MATCH (fm)-[:HasMatchType]->(dst:MatchType {matchField: \"eth_dst\", matchValue: $eth_dst})\n"
			+ "MATCH (fm)-[:HasMatchType]->(src:MatchType {matchField: \"eth_src\", matchValue: $eth_src})\n"
			+ "DETACH DELETE fr, fm, dst, src, fa, at")
	public void deleteFlowRuleSrcDst(String forwardingDeviceID, int priority, String eth_dst,
			String eth_src);

	/**
	 * Deletes the flowrule from the the given ForwardingDevice. This function
	 * does not delete the FlowRule Node instead deletes the HasFlowRule relation
	 * from the ForwardingDevice to the FlowRule
	 **/
	@Query("MATCH (s:ForwardingDevice {nodeID: $forwardingDeviceID})\n"
			+ "MATCH (s)-[r:HasFlowRule {priority: $priority}]->(fr)\n"
			+ "MATCH (fr)-[HasFlowMatch]->(fm)\n"
			+ "MATCH (fr)-[:HasFlowAction]->(fa)-[:HasActionType]->(at)\n"
			+ "MATCH (fm)-[:HasMatchType]->(dst:MatchType {matchField: \"eth_dst\", matchValue: $eth_dst})\n"
			+ "DETACH DELETE fr, fm, dst, fa, at")
	public void deleteFlowRuleDst(String forwardingDeviceID, int priority, String eth_dst);

	/**
	 * Deletes the flowrule from the the given ForwardingDevice. This function
	 * does not delete the FlowRule Node instead deletes the HasFlowRule relation
	 * from the ForwardingDevice to the FlowRule
	 **/
	@Query("MATCH (s:ForwardingDevice {nodeID: $forwardingDeviceID})\n"
			+ "MATCH (s)-[r:HasFlowRule {priority: $priority}]->(:FlowRule {nodeID: $flowRuleNodeID})\n"
			+ "DELETE r")
	public void deleteFlowRuleWithFlowID(String forwardingDeviceID, int priority, String flowRuleNodeID);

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
			+ "MERGE (frule)-[:HasFlowMatch]->(fmatch)\n"
			+ "MERGE (frule)-[:HasFlowAction]->(faction)\n")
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
	 * Creates ConnectedTo relation from src ForwardingDevice to dst
	 * ForwardingDevice. This does not create the relation if the src
	 * ForwardingDevice does not exist. If the destination ForwardingDevice does not
	 * exist, the destination ForwardingDevice node will be created and the link is
	 * added to it
	 */
	@Query("MATCH (src:ForwardingDevice {nodeID: $srcID})\n"
			+ "MERGE (dst:ForwardingDevice {nodeID: $dstID})\n"
			+ "MERGE (src)-[link:ConnectedTo {srcPort: $srcPort, dstPort: $dstPort}]->(dst)")
	public void createLink(String srcID, Long srcPort, String dstID, Long dstPort);

	/*
	 * Deletes ConnectedTo relation from src ForwardingDevice to dst
	 * ForwardingDevice if it exists
	 */
	@Query("MATCH (src:ForwardingDevice {nodeID: $srcID}) where src is not null\n"
			+ "MATCH (dst:ForwardingDevice {nodeID: $dstID}) where dst is not null\n"
			+ "MATCH (src)-[link:ConnectedTo {srcPort: $srcPort, dstPort: $dstPort}]->(dst)\n"
			+ "DELETE link")
	public void deleteLink(String srcID, Long srcPort, String dstID, Long dstPort);

	/*
	 * Creates ConnectedTo and ConnectedTo relations between host and
	 * ForwardingDevice.
	 */
	@Query("MATCH (fd:ForwardingDevice {nodeID: $forwardingDeviceID})\n"
			+ "MERGE (host:Host {nodeID: $mac})\n"
			+ "MERGE (host)-[:ConnectedTo {dstPort: $forwardingDevicePort}]->(fd)\n"
			+ "MERGE (fd)-[:ConnectedTo {srcPort: $forwardingDevicePort}]->(host)")
	public void createHost(String mac, String forwardingDeviceID, Long forwardingDevicePort);
}
