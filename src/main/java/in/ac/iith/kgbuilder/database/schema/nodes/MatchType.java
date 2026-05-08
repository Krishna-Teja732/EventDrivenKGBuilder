package in.ac.iith.kgbuilder.database.schema.nodes;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.Label;

public class MatchType extends HashKGNode {

	private String matchField;

	private String matchValue;

	public MatchType(String matchField, String matchValue) {
		super(DigestUtils.sha256Hex(matchField + ":" + matchValue),
				Label.label(MatchType.class.getSimpleName()));
		this.matchField = matchField;
		this.matchValue = matchValue;
	}

	public String matchField() {
		return matchField;
	}

	public String matchValue() {
		return matchValue;
	}

	@Override
	public String toString() {
		return String.format("MatchType[field: %s, value: %s]", this.matchField, this.matchValue);
	}
}
