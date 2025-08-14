package in.ac.iith.kgbuilder.database.repository;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.data.repository.query.Param;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowMatch;
import in.ac.iith.kgbuilder.database.schema.nodes.FlowTable;
import in.ac.iith.kgbuilder.database.schema.nodes.OpenFlowSwitch;

public interface OpenFlowSwitchRepository extends Neo4jRepository<OpenFlowSwitch, Long> {

	@Query("MATCH (s:OpenFlowSwitch {datapathID: $switch.__id__})\n"
			+ "MATCH (s)-[:HasFlowTable]->(table:FlowTable {tableID: $tableID})\n"
			+ "MATCH (table)-[r:HasFlowRule {priority: $priority}]->()-[:HasMatch]->(:FlowMatch {nodeID: $match.__id__})\n"
			+ "delete r")
	public void deleteFlowRule(@Param("switch") OpenFlowSwitch ofpSwitch, int priority,
			Long tableID,
			@Param("match") FlowMatch match);
}
