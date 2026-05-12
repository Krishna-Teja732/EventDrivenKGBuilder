package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Map;

import org.apache.commons.codec.digest.DigestUtils;

public class FlowRule extends HashKGNode {

	private FlowRule() {
	}

	public static String buildNodeID(String flowMatchID, String flowActionID) {
		return DigestUtils.sha256Hex(flowMatchID + ":" + flowActionID);
	}

	@Override
	public String toString() {
		return String.format("FlowRule[%s]", props);
	}
}
