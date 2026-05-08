package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Objects;
import org.neo4j.graphdb.Label;

public class HashKGNode {

	protected final String nodeID;

	protected final Label label;

	public HashKGNode(String nodeID, Label label) {
		this.nodeID = nodeID;
		this.label = label;
	}

	public String nodeID() {
		return this.nodeID;
	}

	public Label label() {
		return this.label;
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof HashKGNode node)) {
			return false;
		}
		return this.nodeID == node.nodeID;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.nodeID);
	}
}
