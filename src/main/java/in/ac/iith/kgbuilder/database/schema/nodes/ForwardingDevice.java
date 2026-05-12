package in.ac.iith.kgbuilder.database.schema.nodes;

import org.neo4j.graphdb.Label;

public class ForwardingDevice extends HashKGNode {

	public ForwardingDevice(String nodeID) {
		super(nodeID);
	}

	@Override
	public String toString() {
		return String.format("ForwardingDevice[nodeID: %s]", this.nodeID);
	}
}
