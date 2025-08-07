package in.ac.iith.kgbuilder.database.repositories;

import org.springframework.data.neo4j.repository.Neo4jRepository;

import in.ac.iith.kgbuilder.database.schema.nodes.FlowTable;

public interface FlowTableRepository extends Neo4jRepository<FlowTable, String> {
}
