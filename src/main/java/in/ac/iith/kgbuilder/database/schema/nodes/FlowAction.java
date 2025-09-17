package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.ArrayList;
import java.util.Objects;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;

@Node
public class FlowAction {

	@Id
	private String nodeID;

	@Relationship(type = "HasActionType", direction = Direction.OUTGOING)
	private ArrayList<HasActionType> hasActionTypes;

	public FlowAction(ArrayList<HasActionType> hasActionTypes) {
		this.nodeID = buildNodeID(hasActionTypes);
		this.hasActionTypes = hasActionTypes;
	}

	private String buildNodeID(ArrayList<HasActionType> actionTypes) {
		StringBuilder builder = new StringBuilder();
		for (HasActionType hasActionType : actionTypes) {
			builder.append(hasActionType.getOrder() + ":" + hasActionType.getActionType().getNodeID()
					+ ":");
		}
		return DigestUtils.sha256Hex(builder.toString());
	}

	public String getNodeID() {
		return nodeID;
	}

	public ArrayList<HasActionType> getHasActionTypes() {
		return hasActionTypes;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof FlowAction)) {
			return false;
		}
		return ((FlowAction) obj).nodeID.equals(this.nodeID);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.hasActionTypes);
	}

	@Override
	public String toString() {
		return String.format("FlowAction[%s]", hasActionTypes.toString());
	}
}
