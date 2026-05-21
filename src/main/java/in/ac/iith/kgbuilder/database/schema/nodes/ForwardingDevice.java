package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;

import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;
import org.springframework.data.neo4j.core.schema.Relationship.Direction;

@Node
public class ForwardingDevice {

	@Id
	private String nodeID;

	public ForwardingDevice(String nodeID) {
		this.nodeID = nodeID;
	}

	@Override
	public boolean equals(Object object) {
		if (!(object instanceof ForwardingDevice)) {
			return false;
		}
		ForwardingDevice device = (ForwardingDevice) object;
		return this.nodeID == device.nodeID;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.nodeID);
	}

	@Override
	public String toString() {
		return String.format("ForwardingDevice[id: %d]", this.nodeID);
	}

}
