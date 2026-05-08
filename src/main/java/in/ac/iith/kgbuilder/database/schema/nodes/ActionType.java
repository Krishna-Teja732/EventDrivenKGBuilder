package in.ac.iith.kgbuilder.database.schema.nodes;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.Label;

public class ActionType extends HashKGNode {

	private String actionType;

	private String actionAttribute;

	public ActionType(String actionType, String actionAttribute) {
		super(DigestUtils.sha256Hex(actionType + ":" + actionAttribute),
				Label.label(ActionType.class.getSimpleName()));
		this.actionType = actionType;
		this.actionAttribute = actionAttribute;
	}

	public String actionType() {
		return actionType;
	}

	public String actionAttribute() {
		return actionAttribute;
	}

	@Override
	public String toString() {
		return String.format("ActionType[type: %s, attrib: %s]", this.actionType, this.actionAttribute);
	}
}
