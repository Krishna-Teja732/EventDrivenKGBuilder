package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FlowAction extends HashKGNode {

	private FlowAction() {
	}

	public static String buildNodeID(List<Map<String, Object>> actionTypes) {
		return UUID.randomUUID().toString();
	}

	@Override
	public String toString() {
		return String.format("FlowAction[%s]", props);
	}
}
