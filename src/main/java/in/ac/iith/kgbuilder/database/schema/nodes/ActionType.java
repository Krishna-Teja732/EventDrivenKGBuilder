package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Objects;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

@Node
public class ActionType {

	@Id
	private String nodeID;

	private String actionType;

	private String actionAttribute;

	public ActionType(String actionType, String actionAttribute) {
		this.nodeID = actionType + ":" + actionAttribute;
		this.actionType = actionType;
		this.actionAttribute = actionAttribute;
	}

	public String getNodeID() {
		return nodeID;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof ActionType)) {
			return false;
		}
		return ((ActionType) obj).nodeID.equals(this.nodeID);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.nodeID);
	}
}
