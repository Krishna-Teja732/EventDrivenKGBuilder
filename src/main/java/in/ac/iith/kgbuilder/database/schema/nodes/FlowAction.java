package in.ac.iith.kgbuilder.database.schema.nodes;

import java.util.ArrayList;

import org.apache.commons.codec.digest.DigestUtils;
import org.neo4j.graphdb.Label;

import in.ac.iith.kgbuilder.database.schema.relations.HasActionType;

public class FlowAction extends HashKGNode {

	private ArrayList<HasActionType> hasActionTypes;

	public FlowAction(ArrayList<HasActionType> hasActionTypes) {
		super(buildNodeID(hasActionTypes), Label.label(FlowAction.class.getSimpleName()));
		this.hasActionTypes = hasActionTypes;
	}

	private static String buildNodeID(ArrayList<HasActionType> actionTypes) {
		StringBuilder builder = new StringBuilder();
		for (HasActionType hasActionType : actionTypes) {
			builder.append(hasActionType.order() + ":" + hasActionType.actionType().nodeID()
					+ ":");
		}
		return DigestUtils.sha256Hex(builder.toString());
	}

	public ArrayList<HasActionType> getHasActionTypes() {
		return hasActionTypes;
	}

	@Override
	public String toString() {
		return String.format("FlowAction[%s]", hasActionTypes.toString());
	}
}
