package in.ac.iith.kgbuilder.database.schema.relations;

import java.util.Objects;
import org.neo4j.graphdb.RelationshipType;

public class HashKGRelation {

	protected final String relationID;

	protected final RelationshipType type;

	public HashKGRelation(String relationID, RelationshipType type) {
		this.relationID = relationID;
		this.type = type;
	}

	public String relationID() {
		return this.relationID;
	}

	public RelationshipType type() {
		return this.type;
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof HashKGRelation node)) {
			return false;
		}
		return this.relationID == node.relationID;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.relationID);
	}
}
