import os
import psutil
import signal
import argparse
import numpy as np
from time import sleep, time
from pathlib import Path
from subprocess import Popen, run
from constants import TOPOLOGY, FLOW_TUPLE
from send_requests import main as send_requests_helper


def wait(seconds: int):
    for count in range(1, seconds + 1):
        print(f"\r Waiting: {count}/{seconds}", end="")
        sleep(1)
    print()


def do_exp(name, rate, approach, count=10):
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
                    "nice",
                    "-n",
                    "-19",
                    "java",
                    "-jar",
                    KGBUILDER_PATH,
                ]
            ).pid
        )
        wait(20)

        print(
            f"\n----------------Sending KG events {name}: Iteration {iteration}/{count}, rate: {rate} ----------------\n"
        )
        send_requests_helper(name, rate, True)

        print(f"\n----------------Waiting for KG Builder to complete----------------\n")
        idle_count = 0
        start = time()
        while idle_count <= 30:
            sleep(1)
            print(f"\rWaiting: {idle_count}/{30}", end="")
            if kgbuilder_proc.cpu_percent() <= 3:
                idle_count += 1
            else:
                idle_count = 0

        print(f"\nTime to finish processing events: {time() - start - 30}s")

        print("\n\n----------------Stopping KG Builder----------------\n")
        kgbuilder_proc.send_signal(signal.SIGINT)
        wait(10)

    for file in ["event_metrics", "event_info"]:
        file_path = CUR_DIR.joinpath("run", "debug", f"{file}.csv")
        new_location = CUR_DIR.joinpath(
            "metrics", f"{file}_{name}_{rate}_{approach}.csv"
        )
        run(["mv", "-v", file_path, new_location])


def init_arg_parse() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="Test HashKG at different topologies and different input event rates",
    )
    parser.add_argument("-min_ev_rate", default=600)
    parser.add_argument("-max_ev_rate", default=1000)
    parser.add_argument("-step_ev_rate", default=100)
    parser.add_argument("-iterations", default=10)
    parser.add_argument("approach", choices=["id_with_skip", "id", "no_id"])
    return parser


if __name__ == "__main__":
    args = init_arg_parse().parse_args()
    min_rate = int(args.min_ev_rate)
    max_rate = int(args.max_ev_rate)
    step = int(args.step_ev_rate)
    iters = int(args.iterations)
    approach = args.approach

    CUR_DIR = Path(os.path.realpath(__file__)).parent.absolute()
    DOCKER_DIR = CUR_DIR.parent.joinpath("docker", "docker-compose.yaml")
    KGBUILDER_PATH = CUR_DIR.parent.joinpath(
        "build", "libs", "kgbuilder-0.0.1-SNAPSHOT.jar"
    ).absolute()
    # Use static path to be safe
    # NEO4J_DATA_DIR = CUR_DIR.parent.joinpath("docker", "neo4j", "data")
    NEO4J_DATA_DIR = "/home/teja/Files/Packages/NetworkEngineeringProject/kgbuilder/docker/neo4j/data"
    print(f"Script Dir: {CUR_DIR}")
    print(f"Docker Dir: {DOCKER_DIR}")
    print(f"Neo4j data Dir: {NEO4J_DATA_DIR}")
    print(f"KGBuilder Dir: {KGBUILDER_PATH}")

    EVENT_RATES = np.arange(min_rate, max_rate + 1, step)
    for topo in TOPOLOGY:
        for flow in FLOW_TUPLE:
            for rate in EVENT_RATES:
                do_exp(f"{topo}{flow}", rate, approach, iters)
