package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;

import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class FlowMatch {

	@Id
	private String nodeID;

	@Relationship(type = "HasMatchType", direction = Direction.OUTGOING)
	private HashSet<MatchType> matchTypes;

	public FlowMatch(HashSet<MatchType> matchTypes) {
		this.nodeID = buildNodeID(matchTypes);
		this.matchTypes = matchTypes;
	}

	private String buildNodeID(HashSet<MatchType> matchTypes) {
		StringBuilder builder = new StringBuilder();

		matchTypes.stream().sorted(Comparator.comparing(MatchType::getNodeID))
				.forEach((matchType) -> builder.append(matchType).append(":"));

		return DigestUtils.sha256Hex(builder.toString());
	}

	public String getNodeID() {
		return nodeID;
	}

	public HashSet<MatchType> getMatchTypes() {
		return matchTypes;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof FlowMatch)) {
			return false;
		}
		return ((FlowMatch) obj).nodeID.equals(this.nodeID);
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
