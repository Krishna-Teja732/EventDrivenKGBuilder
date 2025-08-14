package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class OpenFlowSwitch {

	@Id
	private Long datapathID;

	@Relationship(type = "HasFlowTable", direction = Direction.OUTGOING)
	private HashSet<FlowTable> flowTables = new HashSet<>();

	public OpenFlowSwitch(Long datapathID) {
		this.datapathID = datapathID;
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
		FlowTable flowTable = new FlowTable(tableID, this.datapathID);
		if (!this.flowTables.contains(flowTable)) {
			this.flowTables.add(flowTable);
		}
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof OpenFlowSwitch)) {
			return false;
		}
		OpenFlowSwitch openFlowSwitch = (OpenFlowSwitch) object;
		return this.datapathID == openFlowSwitch.datapathID;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.datapathID);
	}

	@Override
	public String toString() {
		return String.format("OpenFlowSwitch[ dpid: %d, %s]", this.datapathID, this.flowTables);
	}

}
