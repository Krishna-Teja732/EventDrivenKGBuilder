package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.UUID;

public class MatchType extends HashKGNode {

	private MatchType() {
	}

	public static String buildNodeID(String matchField, String matchValue) {
		return UUID.randomUUID().toString();
	}

	@Override
	public String toString() {
		return String.format("MatchType[%s]", props.toString());
	}
}
