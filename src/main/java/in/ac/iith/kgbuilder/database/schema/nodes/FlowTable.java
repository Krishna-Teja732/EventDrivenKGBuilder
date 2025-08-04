package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;

import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class FlowTable {

	@Id
	private String graphID;

	private Long tableID;

	private Long dataPathID;

	@Relationship(type = "HAS_FLOW_RULE", direction = Direction.OUTGOING)
	private HashSet<FlowRule> flowRules;

	public FlowTable(Long tableID, Long dataPathID) {
		this.tableID = tableID;
		this.dataPathID = dataPathID;
		this.graphID = dataPathID + ":" + tableID;
	}

}
