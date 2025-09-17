package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Objects;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

@Node
public class ActionType {

	@Id
	private String nodeID;

	private String actionType;

	private String actionAttribute;

	public ActionType(String actionType, String actionAttribute) {
		this.nodeID = DigestUtils.sha256Hex(actionType + ":" + actionAttribute);
		this.actionType = actionType;
		this.actionAttribute = actionAttribute;
	}

	public String getNodeID() {
		return nodeID;
	}

	public String getActionType() {
		return actionType;
	}

	public String getActionAttribute() {
		return actionAttribute;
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

	@Override
	public String toString() {
		return String.format("ActionType[type: %s, attrib: %s]", this.actionType, this.actionAttribute);
	}
}
