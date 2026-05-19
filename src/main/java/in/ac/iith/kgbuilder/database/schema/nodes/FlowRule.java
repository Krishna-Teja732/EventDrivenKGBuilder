package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.UUID;

public class FlowRule extends HashKGNode {

	private FlowRule() {
	}

	public static String buildNodeID(String flowMatchID, String flowActionID) {
		return UUID.randomUUID().toString();
	}

	@Override
	public String toString() {
		return String.format("FlowRule[%s]", props);
	}
}
