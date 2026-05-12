package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.List;
import java.util.Map;

import org.apache.commons.codec.digest.DigestUtils;

public class FlowAction extends HashKGNode {

	private FlowAction() {
	}

	public static String buildNodeID(List<Map<String, Object>> actionTypes) {
		StringBuilder builder = new StringBuilder();
		for (Map<String, Object> actionType : actionTypes) {
			builder.append(actionType.get("order") + ":" + actionType.get("nodeID") + ":");
		}
		return DigestUtils.sha256Hex(builder.toString());
	}

	@Override
	public String toString() {
		return String.format("FlowAction[%s]", props);
	}
}
