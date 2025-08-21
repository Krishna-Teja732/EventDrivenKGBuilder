package in.ac.iith.kgbuilder.database.schema.relations;

import java.util.Objects;

import org.springframework.data.neo4j.core.schema.RelationshipId;
import org.springframework.data.neo4j.core.schema.RelationshipProperties;
import org.springframework.data.neo4j.core.schema.TargetNode;

import in.ac.iith.kgbuilder.database.schema.nodes.ActionType;

@RelationshipProperties
public class HasActionType {

	@RelationshipId
	private String id;

	private int order;

	@TargetNode
	private ActionType actionType;

	public HasActionType(int order, ActionType actionType) {
		this.actionType = actionType;
		this.order = order;
	}

	public int getOrder() {
		return order;
	}

	public ActionType getActionType() {
		return actionType;
	}

	@Override
	public boolean equals(Object obj) {
		if (!(obj instanceof HasActionType)) {
			return false;
		}
		HasActionType hasActionType = (HasActionType) obj;
		return Objects.equals(this.actionType, hasActionType.actionType)
				&& Objects.equals(this.order, hasActionType.order);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.order, this.actionType);
	}

	@Override
	public String toString() {
		return String.format("HasActionType[order: %d, %s]", order, actionType);
	}
}
