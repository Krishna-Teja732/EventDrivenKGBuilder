package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;
import java.util.Objects;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class FlowMatch {

	// #TODO: Check if objects.hash is sufficient or SHA hashes needs to used to get
	// the ID
	@Id
	private int nodeID;

	@Relationship(type = "HasMatchType", direction = Direction.OUTGOING)
	private HashSet<MatchType> matchTypes;

	public FlowMatch(HashSet<MatchType> matchTypes) {
		this.nodeID = matchTypes.hashCode();
		this.matchTypes = matchTypes;
	}

	public int getNodeID() {
		return nodeID;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof FlowMatch)) {
			return false;
		}
		return ((FlowMatch) obj).nodeID == this.nodeID;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(matchTypes);
	}

	@Override
	public String toString() {
		return String.format("FlowMatch[%s]", this.matchTypes.toString());
	}
}
