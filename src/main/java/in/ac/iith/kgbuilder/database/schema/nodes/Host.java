package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Map;

import org.neo4j.graphdb.Label;

public class Host extends HashKGNode {

	public Host(String nodeID, Long forwardingDevicePort) {
		super(nodeID);
		props = Map.of("nodeID", nodeID,
				"forwardingDevicePort", forwardingDevicePort);
	}

	public Long forwardingDevicePort() {
		return (Long) props.get("forwardingDevicePort");
	}

	@Override
	public String toString() {
		return String.format("Host[%s]", props);
	}
}
