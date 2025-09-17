package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Objects;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.IdGenerator;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class FlowRule {

	@Id
	private String nodeID;

	@Relationship(type = "HasMatch", direction = Direction.OUTGOING)
	private FlowMatch flowMatch;

	@Relationship(type = "HasAction", direction = Direction.OUTGOING)
	private FlowAction flowAction;

	public FlowRule(FlowMatch flowMatch, FlowAction flowAction) {
		this.nodeID = DigestUtils.sha256Hex(flowMatch.getNodeID() + ":" + flowAction.getNodeID());
		this.flowMatch = flowMatch;
		this.flowAction = flowAction;
	}

	public FlowMatch getFlowMatch() {
		return this.flowMatch;
	}

	public FlowAction getFlowAction() {
		return this.flowAction;
	}

	public String getNodeID() {
		return nodeID;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof FlowRule)) {
			return false;
		}
		return ((FlowRule) obj).nodeID.equals(this.nodeID);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(nodeID);
	}

	@Override
	public String toString() {
		return String.format("FlowRule[%s, %s]", flowMatch, flowAction);
	}
}
