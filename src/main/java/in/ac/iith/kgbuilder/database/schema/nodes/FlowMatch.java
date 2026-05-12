package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.List;
import java.util.Map;

import org.apache.commons.codec.digest.DigestUtils;

public class FlowMatch extends HashKGNode {

	private FlowMatch() {
	}

	public static String buildNodeID(List<Map<String, Object>> matchTypes) {
		StringBuilder builder = new StringBuilder();
		for (Map<String, Object> matchType : matchTypes) {
			builder.append(matchType.get("nodeID") + ":");
		}

		return DigestUtils.sha256Hex(builder.toString());
	}

	@Override
	public String toString() {
		return String.format("FlowMatch[%s]", props);
	}
}
