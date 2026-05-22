package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Objects;
import java.util.UUID;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;

@Node
public class MatchType {

	@Id
	private String nodeID;

	private String matchField;

	private String matchValue;

	public MatchType(String matchField, String matchValue) {
		this.nodeID = UUID.randomUUID().toString();
		this.matchField = matchField;
		this.matchValue = matchValue;
	}

	public String getNodeID() {
		return nodeID;
	}

	public String getMatchField() {
		return matchField;
	}

	public String getMatchValue() {
		return matchValue;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof MatchType)) {
			return false;
		}
		return ((MatchType) obj).nodeID.equals(this.nodeID);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.nodeID);
	}

	@Override
	public String toString() {
		return String.format("MatchType[field: %s, value: %s]", this.matchField, this.matchValue);
	}
}
