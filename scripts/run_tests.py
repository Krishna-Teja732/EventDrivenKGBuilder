import os
import psutil
import signal
import argparse
import numpy as np
from time import sleep
from pathlib import Path
from subprocess import Popen, run

import send_requests

EXPERIMENTS = [
    "ktree10ecmpv1",
    "ktree10ecmpv2",
    "ktree10ecmpv3",
    "ktree12ecmpv1",
    "ktree12ecmpv2",
    "ktree12ecmpv3",
]


CUR_DIR = Path(os.path.realpath(__file__)).parent.absolute()
KGBUILDER_PATH = CUR_DIR.parent.joinpath(
    "build", "libs", "kgbuilder-0.0.1-SNAPSHOT.jar"
).absolute()

print(f"Script Dir: {CUR_DIR}")
print(f"KGBuilder Dir: {KGBUILDER_PATH}")


def wait(seconds: int):
    for count in range(1, seconds + 1):
        print(f"\r Waiting: {count}/{seconds}", end="")
        sleep(1)
    print()


def do_exp(name, rate, count, pagecache, heap):

    for iteration in range(1, count + 1):
        print(f"\n----------------Starting KG Builder pid----------------\n")
        kgbuilder_proc = psutil.Process(
            Popen(
                [
                    "java",
                    f"-Xmx{heap}g",
                    "-jar",
                    f"-Dneo4j.pagecache={pagecache}",
                    f"-Dneo4j.heap={heap}",
                    "-Dneo4j.bolt=false",
                    KGBUILDER_PATH,
                ]
            ).pid
        )
        kgbuilder_proc.nice(-19)
        wait(30)

        print(
            f"\n----------------Sending KG events {name}: Iteration {iteration}/{count}, rate: {rate} ----------------\n"
        )
        send_requests.main(name, rate, True)

        print(f"\n----------------Waiting for KG Builder to complete----------------\n")
        idle_count = 0
        while idle_count <= 30:
            sleep(1)
            print(f"\rWaiting: {idle_count}/{30}", end="")
            if kgbuilder_proc.cpu_percent() <= 3:
                idle_count += 1
            else:
                idle_count = 0

        print("\n\n----------------Stopping KG Builder----------------\n")
        kgbuilder_proc.send_signal(signal.SIGINT)
        wait(30)

    for file in ["event_metrics", "node_info", "event_info"]:
        file_path = CUR_DIR.joinpath("run/debug", f"{file}.csv")
        new_location = CUR_DIR.joinpath("metrics", f"{file}_{name}_{rate}_id.csv")
        run(["mv", "-v", file_path, new_location])


def init_arg_parse() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="Extract Event Processing Time, Queuing delay and Execution Time for raw data",
        description="Extract event metrics for different event rates for raw data and write it to csv file",
    )
    parser.add_argument("-min_ev_rate", default=600)
    parser.add_argument("-max_ev_rate", default=1000)
    parser.add_argument("-step_ev_rate", default=100)
    parser.add_argument("-iterations", default=10)
    parser.add_argument("-pagecache", default=20)
    parser.add_argument("-heap", default=10)
    return parser


if __name__ == "__main__":
    args = init_arg_parse().parse_args()
    min_rate = int(args.min_ev_rate)
    max_rate = int(args.max_ev_rate)
    step = int(args.step_ev_rate)
    iters = int(args.iterations)
    pagecache = int(args.pagecache)
    heap = int(args.heap)

    EVENT_RATES = np.arange(min_rate, max_rate + 1, step)
    for name in EXPERIMENTS:
        for rate in EVENT_RATES:
            do_exp(name, rate, iters, pagecache, heap)
