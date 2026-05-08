package in.ac.iith.kgbuilder.database.schema.nodes;

import org.neo4j.graphdb.Label;

public class Host extends HashKGNode {
	private final Long forwardingDevicePort;

	public Host(String nodeID, Long forwardingDevicePort) {
		super(nodeID, Label.label(Host.class.getSimpleName()));
		this.forwardingDevicePort = forwardingDevicePort;
	}

	public Long forwardingDevicePort() {
		return forwardingDevicePort;
	}

	@Override
	public String toString() {
		return String.format("Host[nodeID: %s]", this.nodeID);
	}
}
