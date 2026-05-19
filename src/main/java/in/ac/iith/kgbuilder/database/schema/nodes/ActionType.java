package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.UUID;

public class ActionType extends HashKGNode {

	private ActionType() {
	}

	public static String buildNodeID(String actionType, String actionAttribute) {
		return UUID.randomUUID().toString();
	}

	@Override
	public String toString() {
		return String.format("ActionType[type: %s, attrib: %s]", props.toString());
	}
}
