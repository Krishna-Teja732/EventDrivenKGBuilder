import os
import psutil
import signal
import numpy as np
from time import sleep
from pathlib import Path
from subprocess import Popen, run

import send_requests

EXPERIMENTS = [
    "ktree10ecmpv2",
    "ktree10ecmpv1",
    "ktree10ecmp",
    "ktree12ecmpv2",
    "ktree12ecmpv1",
    "ktree12ecmp",
]
EVENT_RATES = np.arange(300, 1100, 100)

CUR_DIR = Path(os.path.realpath(__file__)).parent.absolute()
DOCKER_DIR = CUR_DIR.parent.joinpath("docker", "docker-compose.yaml")
KGBUILDER_PATH = CUR_DIR.parent.joinpath(
    "build", "libs", "kgbuilder-0.0.1-SNAPSHOT.jar"
).absolute()

# Use static path to be safe
# NEO4J_DATA_DIR = CUR_DIR.parent.joinpath("docker", "neo4j", "data")
NEO4J_DATA_DIR = (
    "/home/teja/Files/Packages/NetworkEngineeringProject/kgbuilder/docker/neo4j/data"
)

print(f"Script Dir: {CUR_DIR}")
print(f"Docker Dir: {DOCKER_DIR}")
print(f"Neo4j data Dir: {NEO4J_DATA_DIR}")
print(f"KGBuilder Dir: {KGBUILDER_PATH}")


def wait(seconds: int):
    for count in range(1, seconds + 1):
        print(f"\r Waiting: {count}/{seconds}", end="")
        sleep(1)
    print()


def do_exp(name, rate, count=10):
    for iteration in range(1, count + 1):
        print(f"\n----------------Stopping Neo4j Container----------------\n")
        run(["docker", "compose", "-f", DOCKER_DIR, "kill"])

        print(f"\n----------------Removing Neo4j data dir----------------\n")
        print(f"Neo4j data Dir: {NEO4J_DATA_DIR}")
        run(["rm", "-r", NEO4J_DATA_DIR])

        print(f"\n----------------Starting Neo4j Container----------------")
        run(["docker", "compose", "-f", DOCKER_DIR, "up", "-d"])
        print(f"----------------Wait for Neo4j Container init----------------\n")
        wait(20)

        print(f"\n----------------Starting KG Builder pid----------------\n")
        kgbuilder_proc = psutil.Process(
            Popen(
                [
                    "chrt",
                    "-f",
                    "97",
                    "java",
                    "-Ddatabase.constraints.create=true",
                    "-jar",
                    KGBUILDER_PATH,
                ]
            ).pid
        )
        wait(20)

        print(
            f"\n----------------Sending KG events {name}: Iteration {iteration}/{count}, rate: {rate} ----------------\n"
        )
        send_requests.main(name, rate, True)

        print(f"\n----------------Waiting for KG Builder to complete----------------\n")
        idle_count = 0
        while idle_count <= 30:
            sleep(1)
            print(f"\rWaiting: {idle_count}/{30}", end="")
            if kgbuilder_proc.cpu_percent() <= 1:
                idle_count += 1
            else:
                idle_count = 0

        print("\n\n----------------Stopping KG Builder----------------\n")
        kgbuilder_proc.send_signal(signal.SIGINT)
        wait(10)

    for file in ["event_metrics", "node_info", "event_info"]:
        file_path = CUR_DIR.joinpath("debug", f"{file}.csv")
        new_location = CUR_DIR.joinpath("metrics", f"{file}_{name}_{rate}_id.csv")
        run(["mv", "-v", file_path, new_location])


if __name__ == "__main__":
    for name in EXPERIMENTS:
        for rate in EVENT_RATES:
            do_exp(name, rate, 10)
