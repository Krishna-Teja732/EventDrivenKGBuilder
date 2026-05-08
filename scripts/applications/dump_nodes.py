from neo4j import GraphDatabase, Transaction, Session
from utils.db_helper import connect_to_database


def dump_nodes(tx: Transaction):
    ALL_NODES_QUERY = "match (fd)-[r:HasFlowRule]->(fr) return fd,fr"
    nodes = tx.run(ALL_NODES_QUERY).fetch(1000000)
    for record in nodes:
        print(record)


if __name__ == "__main__":
    connect_to_database(auth_enabled=False).execute_write(dump_nodes)
