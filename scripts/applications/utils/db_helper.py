from neo4j import GraphDatabase, Transaction, Session
from os import getenv


def connect_to_database(auth_enabled: bool = True) -> Session:
    URI = getenv("NEO4J_DB_URL")
    if URI is None:
        raise Exception(
            "Neo4j DB URL cannot be none. Specify NEO4J_DB_URL in .evn. Use pipenv shell to load env vars"
        )

    if auth_enabled:
        DB_NAME = getenv("NEO4J_DB_NAME")
        DB_PASSWD = getenv("NEO4J_DB_PASSWD")
        if DB_NAME is None or DB_PASSWD is None:
            raise Exception("""
                Neo4j DB name and password not found in .env. Use NEO4J_DB_NAME and NEO4J_DB_PASSWD for DB name and password respectively
                """)
        AUTH = (DB_NAME, DB_PASSWD)
        return GraphDatabase.driver(URI, auth=AUTH).session()

    return GraphDatabase.driver(URI).session()
