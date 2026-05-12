package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.Map;
import org.apache.commons.codec.digest.DigestUtils;

public class MatchType extends HashKGNode {

	private MatchType() {
	}

	public static String buildNodeID(String matchField, String matchValue) {
		return DigestUtils.sha256Hex(matchField + ":" + matchValue);
	}

	@Override
	public String toString() {
		return String.format("MatchType[%s]", props.toString());
	}
}
