package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FlowMatch extends HashKGNode {

	private FlowMatch() {
	}

	public static String buildNodeID(List<Map<String, Object>> matchTypes) {
		return UUID.randomUUID().toString();
	}

	@Override
	public String toString() {
		return String.format("FlowMatch[%s]", props);
	}
}
