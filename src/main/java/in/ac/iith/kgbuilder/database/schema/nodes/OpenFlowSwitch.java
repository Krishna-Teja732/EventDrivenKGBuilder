package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;
import java.util.Objects;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class OpenFlowSwitch {

	@Id
	private Long datapathID;

	// For Ordered Relations refer here:
	// https://neo4j.com/docs/ogm-manual/current/reference/#_ordering
	@Relationship(type = "HasFlowTable", direction = Direction.OUTGOING)
	private HashSet<FlowTable> flowTables = new HashSet<>();

	public OpenFlowSwitch(Long datapathID) {
		this.datapathID = datapathID;
	}

	public void addFlowTable(FlowTable table) {
		this.flowTables.add(table);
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

}
