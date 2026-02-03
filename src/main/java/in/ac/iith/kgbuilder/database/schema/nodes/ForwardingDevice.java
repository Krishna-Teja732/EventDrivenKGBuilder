package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class ForwardingDevice {

	@Id
	private Long nodeID;

	@Relationship(type = "HasFlowTable", direction = Direction.OUTGOING)
	private HashSet<FlowTable> flowTables = new HashSet<>();

	public ForwardingDevice(Long nodeID) {
		this.nodeID = nodeID;
	}

	public boolean hasFlowRule(Long tableID, int priority, FlowRule flowRule) {
		for (FlowTable flowTable : this.flowTables) {
			if (flowTable.getTableID() != tableID) {
				continue;
			}
			return flowTable.hasFlowRule(priority, flowRule);
		}
		return false;
	}

	public Optional<FlowRule> hasFlowMatch(Long tableID, int priority, FlowMatch flowMatch) {
		for (FlowTable flowTable : this.flowTables) {
			if (flowTable.getTableID() != tableID) {
				continue;
			}
			return flowTable.hasFlowMatch(priority, flowMatch);
		}
		return Optional.empty();
	}

	public void addFlowRule(Long tableID, int priority, FlowRule flowRule) {
		this.addFlowTable(tableID);
		for (FlowTable flowTable : this.flowTables) {
			if (flowTable.getTableID() != tableID) {
				continue;
			}
			flowTable.addFlowRule(priority, flowRule);
		}
	}

	private void addFlowTable(Long tableID) {
		FlowTable flowTable = new FlowTable(tableID, this.nodeID);
		if (!this.flowTables.contains(flowTable)) {
			this.flowTables.add(flowTable);
		}
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof ForwardingDevice)) {
			return false;
		}
		ForwardingDevice device = (ForwardingDevice) object;
		return this.nodeID == device.nodeID;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.nodeID);
	}

	@Override
	public String toString() {
		return String.format("ForwardingDevice[ dpid: %d, %s]", this.nodeID, this.flowTables);
	}

}
