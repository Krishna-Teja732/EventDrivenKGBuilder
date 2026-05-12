package in.ac.iith.kgbuilder.database.schema.relations;

import java.util.Objects;
import org.neo4j.graphdb.RelationshipType;

public class HashKGRelation {

	protected String relationID;

	protected HashKGRelation() {
	}

	public HashKGRelation(String relationID, RelationshipType type) {
		this.relationID = relationID;
	}

	public String relationID() {
		return this.relationID;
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
