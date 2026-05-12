package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class HashKGNode {

	protected String nodeID;

	protected Map<String, Object> props;

	protected HashKGNode() {
	}

	public HashKGNode(String nodeID) {
		this.nodeID = nodeID;
	}

	public String nodeID() {
		return this.nodeID;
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

	public Map<String, Object> toMap() {
		return props;
	}
}
