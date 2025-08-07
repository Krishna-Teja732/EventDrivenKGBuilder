package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;
import java.util.Objects;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;

@Node
public class FlowAction {

	// #TODO: Check if objects.hash is sufficient or SHA hashes needs to used to get
	// the ID
	@Id
	private int nodeID;

	@Relationship(type = "HasActionActionType", direction = Direction.OUTGOING)
	private HashSet<HasActionType> hasActionTypes;

	public FlowAction(HashSet<HasActionType> hasActionTypes) {
		this.nodeID = hasActionTypes.hashCode();
		this.hasActionTypes = hasActionTypes;
	}

	public int getNodeID() {
		return nodeID;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof FlowAction)) {
			return false;
		}
		return ((FlowAction) obj).nodeID == this.nodeID;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.hasActionTypes);
	}
}
