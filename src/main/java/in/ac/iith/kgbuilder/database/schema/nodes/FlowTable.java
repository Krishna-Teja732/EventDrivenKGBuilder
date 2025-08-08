package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;
import java.util.Objects;

import org.springframework.data.neo4j.core.schema.GeneratedValue;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

import in.ac.iith.kgbuilder.database.schema.relations.HasFlowRule;

@Node
public class FlowTable {

	@Id
	private String nodeID;

	private Long tableID;

	private Long datapathID;

	@Relationship(type = "HasFlowRule", direction = Direction.OUTGOING)
	private HashSet<HasFlowRule> hasFlowRules = new HashSet<>();

	public FlowTable(Long tableID, Long dataPathID) {
		this.tableID = tableID;
		this.datapathID = dataPathID;
		this.nodeID = dataPathID + ":" + tableID;
	}

	public boolean addFlowRule(int priority, FlowRule flowRule) {
		return this.hasFlowRules.add(new HasFlowRule(priority, flowRule));
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof FlowTable)) {
			return false;
		}
		FlowTable flowTable = (FlowTable) object;
		return this.nodeID == flowTable.nodeID;
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.nodeID);
	}

	@Override
	public String toString() {
		return String.format("FlowTable[%s]", this.hasFlowRules);
	}
}
