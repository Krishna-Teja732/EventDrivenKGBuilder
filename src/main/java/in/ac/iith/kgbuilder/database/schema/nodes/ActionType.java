package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Map;

import org.apache.commons.codec.digest.DigestUtils;

public class ActionType extends HashKGNode {

	private ActionType() {
	}

	public static String buildNodeID(String actionType, String actionAttribute) {
		return DigestUtils.sha256Hex(actionType + ":" + actionAttribute);
	}

	@Override
	public String toString() {
		return String.format("ActionType[type: %s, attrib: %s]", props.toString());
	}
}
